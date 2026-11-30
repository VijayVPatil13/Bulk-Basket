package com.bulkbasket.fulfillment.service;

import com.bulkbasket.fulfillment.client.OrderServiceClient;
import com.bulkbasket.fulfillment.dto.PaymentDto.*;
import com.bulkbasket.fulfillment.model.DeliveryStatus;
import com.bulkbasket.fulfillment.model.InvoiceStatus;
import com.bulkbasket.fulfillment.model.FulfillmentDelivery;
import com.bulkbasket.fulfillment.model.ResidentInvoice;
import com.bulkbasket.fulfillment.repository.FulfillmentDeliveryRepository;
import com.bulkbasket.fulfillment.repository.ResidentInvoiceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class FulfillmentService {

    private static final Logger log = LoggerFactory.getLogger(FulfillmentService.class);

    private final FulfillmentDeliveryRepository deliveryRepository;
    private final ResidentInvoiceRepository invoiceRepository;
    private final OrderServiceClient orderServiceClient;

    public FulfillmentService(FulfillmentDeliveryRepository deliveryRepository,
                              ResidentInvoiceRepository invoiceRepository,
                              OrderServiceClient orderServiceClient) {
        this.deliveryRepository = deliveryRepository;
        this.invoiceRepository = invoiceRepository;
        this.orderServiceClient = orderServiceClient;
    }

    @Transactional
    public DeliveryResponse generateInvoicesForWindow(Long windowId) {
        return generateInvoices(windowId);
    }

    @Transactional
    public DeliveryResponse generateInvoices(Long windowId) {
        log.info("Generating prorated invoices for windowId={}", windowId);

        List<ResidentShareDto> shares;
        try {
            shares = orderServiceClient.getProratedShares(windowId);
        } catch (Exception e) {
            log.error("Failed to fetch prorated shares from order-service: {}", e.getMessage());
            throw new IllegalStateException("Failed to fetch prorated shares from order-service: " + e.getMessage());
        }

        if (shares == null || shares.isEmpty()) {
            log.warn("No resident shares found for windowId {}", windowId);
        } else {
            for (ResidentShareDto share : shares) {
                Optional<ResidentInvoice> existing = invoiceRepository.findByWindowIdAndResidentId(windowId, share.residentId());
                if (existing.isPresent()) {
                    ResidentInvoice inv = existing.get();
                    inv.setBaseTotal(share.residentBaseTotal());
                    inv.setProratedFinalShare(share.proratedFinalShare());
                    inv.setPriceRatio(share.priceRatio());
                    invoiceRepository.save(inv);
                } else {
                    ResidentInvoice inv = new ResidentInvoice(
                            windowId,
                            share.residentId(),
                            share.residentEmail(),
                            share.residentName(),
                            share.residentBaseTotal(),
                            share.proratedFinalShare(),
                            share.priceRatio()
                    );
                    invoiceRepository.save(inv);
                }
            }
        }

        FulfillmentDelivery delivery = deliveryRepository.findByWindowId(windowId)
                .orElseGet(() -> new FulfillmentDelivery(windowId));

        if (delivery.getStatus() == null || delivery.getStatus() == DeliveryStatus.PRICE_LOCKED) {
            delivery.setStatus(DeliveryStatus.PRICE_LOCKED);
        }
        delivery.setUpdatedAt(LocalDateTime.now());
        FulfillmentDelivery saved = deliveryRepository.save(delivery);

        return mapToDeliveryResponse(saved);
    }

    @Transactional
    public DeliveryResponse updateDeliveryStatus(Long windowId, DeliveryStatusUpdateRequest req) {
        FulfillmentDelivery delivery = deliveryRepository.findByWindowId(windowId)
                .orElseThrow(() -> new IllegalArgumentException("Delivery record not found for windowId: " + windowId));

        String reqStatus = req.status().trim().toUpperCase();
        DeliveryStatus newStatus = DeliveryStatus.valueOf(reqStatus);

        if (newStatus == DeliveryStatus.OUT_FOR_DELIVERY) {
            delivery.setStatus(DeliveryStatus.OUT_FOR_DELIVERY);
            delivery.setDispatchedAt(LocalDateTime.now());
        } else if (newStatus == DeliveryStatus.DELIVERED_PENDING_PAYMENT) {
            delivery.setStatus(DeliveryStatus.DELIVERED_PENDING_PAYMENT);
            delivery.setDeliveredAt(LocalDateTime.now());
        } else {
            throw new IllegalArgumentException("Vendor can only transition status to OUT_FOR_DELIVERY or DELIVERED_PENDING_PAYMENT");
        }

        if (req.deliveryNotes() != null && !req.deliveryNotes().isBlank()) {
            delivery.setDeliveryNotes(req.deliveryNotes());
        }
        delivery.setUpdatedAt(LocalDateTime.now());
        FulfillmentDelivery saved = deliveryRepository.save(delivery);

        // Sync with order-service
        boolean statusSynced = false;
        try {
            log.info("Notifying order-service delivery status {} for windowId {}", newStatus.name(), windowId);
            orderServiceClient.updateWindowStatus(windowId, new StatusUpdateRequest(newStatus.name(), null));
            statusSynced = true;
        } catch (Exception e) {
            log.warn("Could not notify order-service of delivery status change: {}. Attempting fallback...", e.getMessage());
        }

        if (!statusSynced) {
            try {
                org.springframework.web.client.RestClient restClient = org.springframework.web.client.RestClient.create();
                restClient.post()
                        .uri("http://order-service:8082/api/windows/{windowId}/status", windowId)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .body(new StatusUpdateRequest(newStatus.name(), null))
                        .retrieve()
                        .toBodilessEntity();
                log.info("Successfully synced delivery status with order-service via direct RestClient");
            } catch (Exception e2) {
                log.error("Direct fallback to order-service status update failed: {}", e2.getMessage());
            }
        }

        return mapToDeliveryResponse(saved);
    }

    public DeliveryResponse getDelivery(Long windowId) {
        FulfillmentDelivery delivery = deliveryRepository.findByWindowId(windowId)
                .orElseGet(() -> new FulfillmentDelivery(windowId));
        return mapToDeliveryResponse(delivery);
    }

    public DeliveryResponse mapToDeliveryResponse(FulfillmentDelivery delivery) {
        Long windowId = delivery.getWindowId();
        List<ResidentInvoice> invoices = (windowId != null) ? invoiceRepository.findByWindowId(windowId) : List.of();

        long total = invoices.size();
        long paid = invoices.stream().filter(i -> i.getStatus() == InvoiceStatus.PAID).count();
        long unpaid = total - paid;

        double totalAmount = invoices.stream().mapToDouble(ResidentInvoice::getProratedFinalShare).sum();
        double collectedAmount = invoices.stream()
                .filter(i -> i.getStatus() == InvoiceStatus.PAID)
                .mapToDouble(ResidentInvoice::getProratedFinalShare)
                .sum();

        return new DeliveryResponse(
                delivery.getId(),
                windowId,
                delivery.getStatus(),
                delivery.getDispatchedAt(),
                delivery.getDeliveredAt(),
                delivery.getCompletedAt(),
                delivery.getDeliveryNotes(),
                total,
                paid,
                unpaid,
                Math.round(totalAmount * 100.0) / 100.0,
                Math.round(collectedAmount * 100.0) / 100.0
        );
    }
}
