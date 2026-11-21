package com.bulkbasket.negotiation.service;

import com.bulkbasket.negotiation.client.FulfillmentClient;
import com.bulkbasket.negotiation.client.OrderServiceClient;
import com.bulkbasket.negotiation.dto.NegotiationDto.*;
import com.bulkbasket.negotiation.lock.RedisDistributedLock;
import com.bulkbasket.negotiation.model.NegotiationRoundAudit;
import com.bulkbasket.negotiation.model.NegotiationSession;
import com.bulkbasket.negotiation.model.NegotiationStatus;
import com.bulkbasket.negotiation.model.RoundAction;
import com.bulkbasket.negotiation.repository.NegotiationRoundAuditRepository;
import com.bulkbasket.negotiation.repository.NegotiationSessionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class NegotiationEngineService {

    private static final Logger log = LoggerFactory.getLogger(NegotiationEngineService.class);

    private final NegotiationSessionRepository sessionRepository;
    private final NegotiationRoundAuditRepository auditRepository;
    private final RedisDistributedLock distributedLock;
    private final OrderServiceClient orderServiceClient;
    private final FulfillmentClient fulfillmentClient;

    public NegotiationEngineService(NegotiationSessionRepository sessionRepository,
                                  NegotiationRoundAuditRepository auditRepository,
                                  RedisDistributedLock distributedLock,
                                  OrderServiceClient orderServiceClient,
                                  FulfillmentClient fulfillmentClient) {
        this.sessionRepository = sessionRepository;
        this.auditRepository = auditRepository;
        this.distributedLock = distributedLock;
        this.orderServiceClient = orderServiceClient;
        this.fulfillmentClient = fulfillmentClient;
    }

    @Transactional
    public NegotiationStateResponse initializeSession(InitRequest req) {
        Optional<NegotiationSession> existing = sessionRepository.findByWindowId(req.windowId());
        NegotiationSession session;
        double pBase = req.baselineGrandTotal() != null ? req.baselineGrandTotal() : 0.0;
        double pStart = Math.round(pBase * 0.70 * 100.0) / 100.0;
        double pMax = Math.round(pBase * 0.90 * 100.0) / 100.0;

        if (existing.isPresent()) {
            session = existing.get();
            session.setBaselineGrandTotal(pBase);
            session.setMaxMarginPercent(req.maxMarginPercent());
            session.setVendorTargetStartPrice(pStart);
            session.setMaxAcceptablePrice(pMax);
            session.setStatus(NegotiationStatus.AGGREGATED_PENDING_VENDOR);
            session.setUpdatedAt(LocalDateTime.now());
        } else {
            session = new NegotiationSession(req.windowId(), pBase, req.maxMarginPercent());
            session.setVendorTargetStartPrice(pStart);
            session.setMaxAcceptablePrice(pMax);
        }
        NegotiationSession saved = sessionRepository.save(session);
        return mapToResponse(saved);
    }

    public NegotiationStateResponse getNegotiationState(Long windowId) {
        NegotiationSession session = sessionRepository.findByWindowId(windowId)
                .orElseThrow(() -> new IllegalArgumentException("Negotiation session not found for windowId: " + windowId));
        return mapToResponse(session);
    }

    @Transactional
    public NegotiationStateResponse submitQuote(Long windowId, QuoteRequest req) {
        String lockKey = "lock:negotiation:window:" + windowId;
        boolean locked = distributedLock.acquireLock(lockKey, Duration.ofSeconds(15));
        if (!locked) {
            throw new IllegalStateException("Failed to acquire lock for window " + windowId + ". Please retry.");
        }

        try {
            NegotiationSession session = sessionRepository.findByWindowId(windowId)
                    .orElseThrow(() -> new IllegalArgumentException("Negotiation session not found for windowId: " + windowId));

            if (session.getStatus() != NegotiationStatus.AGGREGATED_PENDING_VENDOR) {
                throw new IllegalStateException("Quote cannot be submitted. Current status: " + session.getStatus() + ", required: AGGREGATED_PENDING_VENDOR");
            }

            double pVendor = Math.round(req.vendorPrice() * 100.0) / 100.0;
            double pBase = session.getBaselineGrandTotal();
            double pStart = session.getVendorTargetStartPrice();
            double pMax = session.getMaxAcceptablePrice();

            session.setVendorInitialPrice(pVendor);

            // 1. Immediate Match: P_vendor <= P_start (-30% wholesale discount target met or beaten)
            if (pVendor <= pStart) {
                log.info("Immediate match for windowId {}: P_vendor ({}) <= P_start ({})", windowId, pVendor, pStart);
                session.setStatus(NegotiationStatus.PRICE_LOCKED);
                session.setFinalPrice(pVendor);
                session.setCurrentAttempt(0);
                session.setCurrentCounterOffer(pVendor);
                session.setUpdatedAt(LocalDateTime.now());
                session = sessionRepository.save(session);

                NegotiationRoundAudit matchAudit = new NegotiationRoundAudit(
                        windowId, 0, pVendor, RoundAction.ACCEPTED,
                        "Immediate Auto-Accept: Vendor quote $" + pVendor + " <= Starting Target $" + pStart + " (-30% wholesale discount)"
                );
                auditRepository.save(matchAudit);

                notifyPriceLocked(windowId, pVendor);
                return mapToResponse(session);
            }

            // 2. Spread Calculation: P_vendor > P_start -> Start 3-Attempt Automated Negotiation
            double pUpper = Math.min(pVendor, pMax);
            double delta = Math.round((pUpper - pStart) * 100.0) / 100.0;
            double attempt1Offer = Math.round((pStart + 0.25 * delta) * 100.0) / 100.0;

            session.setStatus(NegotiationStatus.NEGOTIATING);
            session.setCurrentAttempt(1);
            session.setCurrentCounterOffer(attempt1Offer);
            session.setUpdatedAt(LocalDateTime.now());
            session = sessionRepository.save(session);

            NegotiationRoundAudit audit1 = new NegotiationRoundAudit(
                    windowId, 1, attempt1Offer, RoundAction.PENDING,
                    "Automated Attempt 1: 25% concession from target $" + pStart + " (Spread: $" + delta + ")"
            );
            auditRepository.save(audit1);

            notifyStatusChange(windowId, "NEGOTIATING", null);
            return mapToResponse(session);

        } finally {
            distributedLock.releaseLock(lockKey);
        }
    }

    @Transactional
    public NegotiationStateResponse respondToCounterOffer(Long windowId, RespondRequest req) {
        String lockKey = "lock:negotiation:window:" + windowId;
        boolean locked = distributedLock.acquireLock(lockKey, Duration.ofSeconds(15));
        if (!locked) {
            throw new IllegalStateException("Failed to acquire lock for window " + windowId + ". Please retry.");
        }

        try {
            NegotiationSession session = sessionRepository.findByWindowId(windowId)
                    .orElseThrow(() -> new IllegalArgumentException("Negotiation session not found for windowId: " + windowId));

            if (session.getStatus() != NegotiationStatus.NEGOTIATING) {
                throw new IllegalStateException("Cannot respond: session status is " + session.getStatus() + ", required: NEGOTIATING");
            }

            int currentAttempt = session.getCurrentAttempt();
            if (currentAttempt < 1 || currentAttempt > 3) {
                throw new IllegalStateException("Invalid current attempt: " + currentAttempt);
            }

            NegotiationRoundAudit roundAudit = auditRepository.findByWindowIdAndAttemptNumber(windowId, currentAttempt)
                    .orElseThrow(() -> new IllegalStateException("Audit record not found for attempt " + currentAttempt));

            String action = req.action().trim().toUpperCase();

            if ("ACCEPT".equals(action)) {
                roundAudit.setVendorAction(RoundAction.ACCEPTED);
                roundAudit.setNotes("Vendor accepted Attempt " + currentAttempt + " counter-offer of " + session.getCurrentCounterOffer());
                auditRepository.save(roundAudit);

                double finalPrice = session.getCurrentCounterOffer();
                session.setStatus(NegotiationStatus.PRICE_LOCKED);
                session.setFinalPrice(finalPrice);
                session.setUpdatedAt(LocalDateTime.now());
                session = sessionRepository.save(session);

                notifyPriceLocked(windowId, finalPrice);
                return mapToResponse(session);

            } else if ("REJECT".equals(action)) {
                roundAudit.setVendorAction(RoundAction.REJECTED);
                roundAudit.setNotes("Vendor rejected Attempt " + currentAttempt + " counter-offer of " + session.getCurrentCounterOffer());
                auditRepository.save(roundAudit);

                double pStart = session.getVendorTargetStartPrice();
                double pMax = session.getMaxAcceptablePrice();
                double pVendor = session.getVendorInitialPrice();
                double pUpper = Math.min(pVendor, pMax);
                double delta = Math.round((pUpper - pStart) * 100.0) / 100.0;

                if (currentAttempt == 1) {
                    // Advance to Attempt 2: P_start + 0.50 * delta
                    double attempt2Offer = Math.round((pStart + 0.50 * delta) * 100.0) / 100.0;

                    session.setCurrentAttempt(2);
                    session.setCurrentCounterOffer(attempt2Offer);
                    session.setUpdatedAt(LocalDateTime.now());
                    session = sessionRepository.save(session);

                    NegotiationRoundAudit audit2 = new NegotiationRoundAudit(
                            windowId, 2, attempt2Offer, RoundAction.PENDING,
                            "Automated Attempt 2: 50% concession from target $" + pStart + " (Spread: $" + delta + ")"
                    );
                    auditRepository.save(audit2);
                    return mapToResponse(session);

                } else if (currentAttempt == 2) {
                    // Advance to Attempt 3: min(P_start + 0.85 * delta, P_max)
                    double attempt3Offer = Math.round(Math.min(pStart + 0.85 * delta, pMax) * 100.0) / 100.0;

                    session.setCurrentAttempt(3);
                    session.setCurrentCounterOffer(attempt3Offer);
                    session.setUpdatedAt(LocalDateTime.now());
                    session = sessionRepository.save(session);

                    NegotiationRoundAudit audit3 = new NegotiationRoundAudit(
                            windowId, 3, attempt3Offer, RoundAction.PENDING,
                            "Automated Attempt 3 (Final Auto-Offer): 85% concession capped at ceiling $" + pMax
                    );
                    auditRepository.save(audit3);
                    return mapToResponse(session);

                } else {
                    // Attempt 3 rejected -> Escalate to ADMIN_INTERVENTION_REQUIRED
                    log.info("Attempt 3 rejected for windowId {}. Escalating to ADMIN_INTERVENTION_REQUIRED", windowId);
                    session.setStatus(NegotiationStatus.ADMIN_INTERVENTION_REQUIRED);
                    session.setCurrentCounterOffer(null);
                    session.setUpdatedAt(LocalDateTime.now());
                    session = sessionRepository.save(session);

                    notifyStatusChange(windowId, "ADMIN_INTERVENTION_REQUIRED", null);
                    return mapToResponse(session);
                }
            } else {
                throw new IllegalArgumentException("Invalid action: " + req.action() + ". Must be 'ACCEPT' or 'REJECT'.");
            }

        } finally {
            distributedLock.releaseLock(lockKey);
        }
    }

    @Transactional
    public NegotiationStateResponse adminFinalize(Long windowId, AdminFinalizeRequest req) {
        String lockKey = "lock:negotiation:window:" + windowId;
        boolean locked = distributedLock.acquireLock(lockKey, Duration.ofSeconds(15));
        if (!locked) {
            throw new IllegalStateException("Failed to acquire lock for window " + windowId + ". Please retry.");
        }

        try {
            NegotiationSession session = sessionRepository.findByWindowId(windowId)
                    .orElseThrow(() -> new IllegalArgumentException("Negotiation session not found for windowId: " + windowId));

            if (session.getStatus() != NegotiationStatus.ADMIN_INTERVENTION_REQUIRED) {
                throw new IllegalStateException("Admin finalize requires status ADMIN_INTERVENTION_REQUIRED. Current: " + session.getStatus());
            }

            double finalPrice = Math.round(req.finalPrice() * 100.0) / 100.0;
            session.setStatus(NegotiationStatus.PRICE_LOCKED);
            session.setFinalPrice(finalPrice);
            session.setCurrentCounterOffer(finalPrice);
            session.setUpdatedAt(LocalDateTime.now());
            session = sessionRepository.save(session);

            NegotiationRoundAudit adminAudit = new NegotiationRoundAudit(
                    windowId, 99, finalPrice, RoundAction.ADMIN_OVERRIDE,
                    "Admin manual override: final binding price locked at " + finalPrice
            );
            auditRepository.save(adminAudit);

            notifyPriceLocked(windowId, finalPrice);
            return mapToResponse(session);

        } finally {
            distributedLock.releaseLock(lockKey);
        }
    }

    private void notifyPriceLocked(Long windowId, Double finalPrice) {
        log.info("Notifying order-service and fulfillment-payment-service of PRICE_LOCKED for windowId={}, finalPrice={}", windowId, finalPrice);

        // 1. Synchronously update order-service window to PRICE_LOCKED and set finalPrice
        boolean orderUpdated = false;
        try {
            orderServiceClient.lockPrice(windowId, new LockPriceRequest(finalPrice));
            orderUpdated = true;
            log.info("Successfully locked price in order-service via Feign for windowId={}", windowId);
        } catch (Exception e) {
            log.warn("Feign lockPrice call failed for windowId {}: {}. Attempting fallback...", windowId, e.getMessage());
        }

        if (!orderUpdated) {
            try {
                org.springframework.web.client.RestClient restClient = org.springframework.web.client.RestClient.create();
                restClient.post()
                        .uri("http://order-service:8082/api/windows/{windowId}/lock-price", windowId)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .body(new LockPriceRequest(finalPrice))
                        .retrieve()
                        .toBodilessEntity();
                log.info("Successfully locked price in order-service via direct RestClient for windowId={}", windowId);
            } catch (Exception e2) {
                log.error("Direct RestClient fallback to order-service lockPrice failed for windowId {}: {}", windowId, e2.getMessage());
            }
        }

        // 2. Synchronously trigger invoice generation in fulfillment-payment-service
        boolean invoicesGenerated = false;
        try {
            log.info("Triggering invoice generation in fulfillment-payment-service via Feign for windowId={}", windowId);
            fulfillmentClient.generateInvoices(windowId);
            invoicesGenerated = true;
            log.info("Successfully generated invoices in fulfillment-payment-service via Feign for windowId={}", windowId);
        } catch (Exception e) {
            log.warn("Could not call fulfillmentClient.generateInvoices for windowId {}: {}. Attempting fallback...", windowId, e.getMessage());
        }

        if (!invoicesGenerated) {
            try {
                org.springframework.web.client.RestClient restClient = org.springframework.web.client.RestClient.create();
                restClient.post()
                        .uri("http://fulfillment-payment-service:8084/api/fulfillment/{windowId}/generate-invoices", windowId)
                        .retrieve()
                        .toBodilessEntity();
                log.info("Successfully triggered invoice generation via direct RestClient for windowId={}", windowId);
            } catch (Exception e2) {
                log.error("Direct RestClient fallback to fulfillment-payment-service failed for windowId {}: {}", windowId, e2.getMessage());
            }
        }
    }

    private void notifyStatusChange(Long windowId, String status, Double finalPrice) {
        boolean statusUpdated = false;
        try {
            log.info("Notifying order-service for windowId={}, status={}, finalPrice={}", windowId, status, finalPrice);
            orderServiceClient.updateWindowStatus(windowId, new StatusUpdateRequest(status, finalPrice));
            statusUpdated = true;
        } catch (Exception e) {
            log.warn("Could not notify orderServiceClient for windowId {}: {}. Attempting fallback...", windowId, e.getMessage());
        }

        if (!statusUpdated) {
            try {
                org.springframework.web.client.RestClient restClient = org.springframework.web.client.RestClient.create();
                restClient.post()
                        .uri("http://order-service:8082/api/windows/{windowId}/status", windowId)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .body(new StatusUpdateRequest(status, finalPrice))
                        .retrieve()
                        .toBodilessEntity();
                log.info("Successfully notified order-service status change via direct RestClient for windowId={}", windowId);
            } catch (Exception e2) {
                log.error("Direct RestClient fallback to order-service updateWindowStatus failed: {}", e2.getMessage());
            }
        }
    }

    private NegotiationStateResponse mapToResponse(NegotiationSession session) {
        List<NegotiationRoundAudit> audits = auditRepository.findByWindowIdOrderByAttemptNumberAsc(session.getWindowId());
        List<RoundAuditDto> auditDtos = audits.stream()
                .map(a -> new RoundAuditDto(
                        a.getId(),
                        a.getWindowId(),
                        a.getAttemptNumber(),
                        a.getCounterOfferAmount(),
                        a.getVendorAction(),
                        a.getActionTime(),
                        a.getNotes(),
                        a.getCreatedAt()
                ))
                .toList();

        double pBase = session.getBaselineGrandTotal();
        double pStart = session.getVendorTargetStartPrice();
        double pMax = session.getMaxAcceptablePrice();
        Double delta = session.getVendorInitialPrice() != null ?
                Math.round((Math.min(session.getVendorInitialPrice(), pMax) - pStart) * 100.0) / 100.0 : null;

        return new NegotiationStateResponse(
                session.getId(),
                session.getWindowId(),
                session.getBaselineGrandTotal(),
                pStart,
                pMax,
                session.getMaxMarginPercent(),
                pMax,
                session.getVendorInitialPrice(),
                delta,
                session.getCurrentAttempt(),
                session.getCurrentCounterOffer(),
                session.getStatus(),
                session.getFinalPrice(),
                session.getCreatedAt(),
                session.getUpdatedAt(),
                auditDtos
        );
    }
}
