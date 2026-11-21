package com.bulkbasket.order.service;

import com.bulkbasket.order.client.NegotiationClient;
import com.bulkbasket.order.dto.OrderDto.*;
import com.bulkbasket.order.model.BasketItem;
import com.bulkbasket.order.model.OrderingWindow;
import com.bulkbasket.order.model.WindowStatus;
import com.bulkbasket.order.repository.BasketItemRepository;
import com.bulkbasket.order.repository.OrderingWindowRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class WindowService {

    private static final Logger log = LoggerFactory.getLogger(WindowService.class);

    private final OrderingWindowRepository windowRepository;
    private final BasketItemRepository basketItemRepository;
    private final NegotiationClient negotiationClient;
    private final BasketService basketService;

    public WindowService(OrderingWindowRepository windowRepository,
                         BasketItemRepository basketItemRepository,
                         NegotiationClient negotiationClient,
                         BasketService basketService) {
        this.windowRepository = windowRepository;
        this.basketItemRepository = basketItemRepository;
        this.negotiationClient = negotiationClient;
        this.basketService = basketService;
    }

    public List<WindowResponse> getAllWindows() {
        return windowRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::mapToResponse)
                .toList();
    }

    public WindowResponse getWindowById(Long id) {
        OrderingWindow window = windowRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ordering window not found: " + id));
        return mapToResponse(window);
    }

    @Transactional
    public WindowResponse createWindow(CreateWindowRequest req) {
        LocalDateTime start = req.startTime() != null ? req.startTime() : LocalDateTime.now();
        LocalDateTime end = req.endTime() != null ? req.endTime() : start.plusHours(24);
        Double maxMargin = req.maxMarginPercent() != null ? req.maxMarginPercent() : 20.0;

        OrderingWindow window = new OrderingWindow(req.title(), start, end, maxMargin);
        OrderingWindow saved = windowRepository.save(window);
        return mapToResponse(saved);
    }

    @Transactional
    public WindowResponse updateStatus(Long id, StatusUpdateRequest req) {
        OrderingWindow window = windowRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ordering window not found: " + id));

        if (req.status() != null) {
            window.setStatus(req.status());
        }
        if (req.finalPrice() != null) {
            window.setFinalPrice(Math.round(req.finalPrice() * 100.0) / 100.0);
        }
        window.setUpdatedAt(LocalDateTime.now());
        OrderingWindow saved = windowRepository.save(window);
        log.info("Window {} updated: status={}, finalPrice={}", id, window.getStatus(), window.getFinalPrice());
        return mapToResponse(saved);
    }

    @Transactional
    public WindowResponse lockPrice(Long id, Double finalPrice) {
        OrderingWindow window = windowRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ordering window not found: " + id));

        window.setStatus(WindowStatus.PRICE_LOCKED);
        if (finalPrice != null) {
            window.setFinalPrice(Math.round(finalPrice * 100.0) / 100.0);
        }
        window.setUpdatedAt(LocalDateTime.now());
        OrderingWindow saved = windowRepository.save(window);
        log.info("Window {} locked at finalPrice={}, status={}", id, window.getFinalPrice(), window.getStatus());
        return mapToResponse(saved);
    }

    @Transactional
    public ConsolidatedManifestDto aggregateWindow(Long windowId) {
        OrderingWindow window = windowRepository.findById(windowId)
                .orElseThrow(() -> new IllegalArgumentException("Ordering window not found: " + windowId));

        if (window.getStatus() != WindowStatus.WINDOW_OPEN) {
            throw new IllegalStateException("Window cannot be aggregated. Current status: " + window.getStatus() + ", required: WINDOW_OPEN");
        }

        List<BasketItem> allItems = basketItemRepository.findByWindowId(windowId);
        if (allItems.isEmpty()) {
            throw new IllegalStateException("Cannot aggregate window: no resident basket items submitted yet.");
        }

        double grandTotal = allItems.stream().mapToDouble(BasketItem::getTotalBasePrice).sum();
        grandTotal = Math.round(grandTotal * 100.0) / 100.0;

        window.setStatus(WindowStatus.AGGREGATED_PENDING_VENDOR);
        window.setBaselineGrandTotal(grandTotal);
        window.setUpdatedAt(LocalDateTime.now());
        windowRepository.save(window);

        // Notify negotiation service via Feign client
        try {
            log.info("Notifying negotiation-service for windowId={}, baselineGrandTotal={}, maxMargin={}%",
                    windowId, grandTotal, window.getMaxMarginPercent());
            negotiationClient.initializeNegotiation(
                    new NegotiationInitRequest(windowId, grandTotal, window.getMaxMarginPercent())
            );
        } catch (Exception e) {
            log.warn("Could not notify negotiation-service via Feign directly (service may still be registering): {}", e.getMessage());
        }

        return getManifest(windowId);
    }

    public ConsolidatedManifestDto getManifest(Long windowId) {
        OrderingWindow window = windowRepository.findById(windowId)
                .orElseThrow(() -> new IllegalArgumentException("Ordering window not found: " + windowId));

        List<BasketItem> allItems = basketItemRepository.findByWindowId(windowId);

        // Group by catalog item ID
        Map<Long, List<BasketItem>> grouped = allItems.stream()
                .collect(Collectors.groupingBy(BasketItem::getCatalogItemId));

        List<ManifestItemDto> manifestItems = new ArrayList<>();
        double calculatedTotal = 0.0;
        int totalQuantitySum = 0;

        for (Map.Entry<Long, List<BasketItem>> entry : grouped.entrySet()) {
            List<BasketItem> items = entry.getValue();
            BasketItem sample = items.get(0);

            int totalQty = items.stream().mapToInt(BasketItem::getQuantity).sum();
            double totalBasePrice = items.stream().mapToDouble(BasketItem::getTotalBasePrice).sum();
            totalBasePrice = Math.round(totalBasePrice * 100.0) / 100.0;

            calculatedTotal += totalBasePrice;
            totalQuantitySum += totalQty;

            manifestItems.add(new ManifestItemDto(
                    sample.getCatalogItemId(),
                    sample.getCatalogItemName(),
                    sample.getCategory(),
                    sample.getUnit(),
                    sample.getUnitPrice(),
                    totalQty,
                    totalBasePrice
            ));
        }

        // Sort by SKU name
        manifestItems.sort(Comparator.comparing(ManifestItemDto::name));
        calculatedTotal = Math.round(calculatedTotal * 100.0) / 100.0;

        Double baselineTotal = window.getBaselineGrandTotal() != null ? window.getBaselineGrandTotal() : calculatedTotal;
        Double targetStartPrice = baselineTotal != null ? Math.round(baselineTotal * 0.70 * 100.0) / 100.0 : 0.0;
        Double maxAcceptablePrice = baselineTotal != null ? Math.round(baselineTotal * 0.90 * 100.0) / 100.0 : 0.0;

        return new ConsolidatedManifestDto(
                window.getId(),
                window.getTitle(),
                window.getStatus(),
                baselineTotal,
                targetStartPrice,
                maxAcceptablePrice,
                manifestItems.size(),
                totalQuantitySum,
                manifestItems
        );
    }

    public List<ResidentShareDto> getProratedShares(Long windowId) {
        OrderingWindow window = windowRepository.findById(windowId)
                .orElseThrow(() -> new IllegalArgumentException("Ordering window not found: " + windowId));

        double pBase = (window.getBaselineGrandTotal() != null && window.getBaselineGrandTotal() > 0)
                ? window.getBaselineGrandTotal()
                : 0.0;
        Double pFinal = window.getFinalPrice();

        double ratio;
        if (pFinal != null && pBase > 0) {
            ratio = pFinal / pBase;
        } else {
            ratio = 1.0;
        }

        List<BasketItem> allItems = basketItemRepository.findByWindowId(windowId);
        Map<Long, List<BasketItem>> byResident = allItems.stream()
                .collect(Collectors.groupingBy(BasketItem::getResidentId));

        List<ResidentShareDto> shares = new ArrayList<>();

        for (Map.Entry<Long, List<BasketItem>> entry : byResident.entrySet()) {
            Long residentId = entry.getKey();
            List<BasketItem> residentItems = entry.getValue();
            BasketItem sample = residentItems.get(0);

            double residentBaseTotal = residentItems.stream().mapToDouble(BasketItem::getTotalBasePrice).sum();
            residentBaseTotal = Math.round(residentBaseTotal * 100.0) / 100.0;

            double proratedShare = Math.round(residentBaseTotal * ratio * 100.0) / 100.0;

            List<BasketItemDto> itemDtos = residentItems.stream()
                    .map(basketService::mapToDto)
                    .toList();

            shares.add(new ResidentShareDto(
                    residentId,
                    sample.getResidentEmail(),
                    sample.getResidentName(),
                    residentBaseTotal,
                    proratedShare,
                    Math.round(ratio * 10000.0) / 10000.0,
                    residentItems.size(),
                    itemDtos
            ));
        }

        shares.sort(Comparator.comparing(ResidentShareDto::residentName, Comparator.nullsLast(String::compareTo)));
        return shares;
    }

    private WindowResponse mapToResponse(OrderingWindow window) {
        List<BasketItem> items = basketItemRepository.findByWindowId(window.getId());
        long participantCount = items.stream().map(BasketItem::getResidentId).distinct().count();
        long totalItemsCount = items.stream().mapToInt(BasketItem::getQuantity).sum();

        return new WindowResponse(
                window.getId(),
                window.getTitle(),
                window.getStartTime(),
                window.getEndTime(),
                window.getMaxMarginPercent(),
                window.getStatus(),
                window.getBaselineGrandTotal(),
                window.getFinalPrice(),
                window.getCreatedAt(),
                window.getUpdatedAt(),
                participantCount,
                totalItemsCount
        );
    }
}
