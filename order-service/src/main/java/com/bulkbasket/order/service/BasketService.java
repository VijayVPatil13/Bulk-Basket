package com.bulkbasket.order.service;

import com.bulkbasket.order.dto.OrderDto.*;
import com.bulkbasket.order.model.BasketItem;
import com.bulkbasket.order.model.CatalogItem;
import com.bulkbasket.order.model.OrderingWindow;
import com.bulkbasket.order.model.WindowStatus;
import com.bulkbasket.order.repository.BasketItemRepository;
import com.bulkbasket.order.repository.CatalogItemRepository;
import com.bulkbasket.order.repository.OrderingWindowRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class BasketService {

    private final BasketItemRepository basketItemRepository;
    private final OrderingWindowRepository windowRepository;
    private final CatalogItemRepository catalogItemRepository;

    public BasketService(BasketItemRepository basketItemRepository,
                         OrderingWindowRepository windowRepository,
                         CatalogItemRepository catalogItemRepository) {
        this.basketItemRepository = basketItemRepository;
        this.windowRepository = windowRepository;
        this.catalogItemRepository = catalogItemRepository;
    }

    @Transactional
    public BasketItemDto updateBasketItem(Long residentId, String residentEmail, String residentName, BasketItemRequest req) {
        OrderingWindow window = windowRepository.findById(req.windowId())
                .orElseThrow(() -> new IllegalArgumentException("Ordering window not found: " + req.windowId()));

        if (window.getStatus() != WindowStatus.WINDOW_OPEN) {
            throw new IllegalStateException("Cannot modify basket: Ordering window status is " + window.getStatus() + ", required: WINDOW_OPEN");
        }
        if (LocalDateTime.now().isAfter(window.getEndTime())) {
            throw new IllegalStateException("Cannot modify basket: Ordering window ended at " + window.getEndTime());
        }

        Optional<BasketItem> existingOpt = basketItemRepository.findByWindowIdAndResidentIdAndCatalogItemId(
                req.windowId(), residentId, req.catalogItemId());

        if (req.quantity() == null || req.quantity() <= 0) {
            existingOpt.ifPresent(basketItemRepository::delete);
            return null;
        }

        if (existingOpt.isPresent()) {
            BasketItem item = existingOpt.get();
            item.updateQuantity(req.quantity());
            if (residentName != null && !residentName.isBlank()) {
                item.setResidentName(residentName);
            }
            BasketItem saved = basketItemRepository.save(item);
            return mapToDto(saved);
        } else {
            CatalogItem catalogItem = catalogItemRepository.findById(req.catalogItemId())
                    .orElseThrow(() -> new IllegalArgumentException("Catalog item not found: " + req.catalogItemId()));

            BasketItem newItem = new BasketItem(
                    req.windowId(),
                    residentId,
                    residentEmail,
                    residentName != null ? residentName : residentEmail,
                    catalogItem.getId(),
                    catalogItem.getName(),
                    catalogItem.getCategory(),
                    catalogItem.getUnit(),
                    catalogItem.getBaseUnitPrice(),
                    req.quantity()
            );
            BasketItem saved = basketItemRepository.save(newItem);
            return mapToDto(saved);
        }
    }

    public ResidentBasketSummaryDto getResidentBasket(Long windowId, Long residentId) {
        List<BasketItem> items = basketItemRepository.findByWindowIdAndResidentId(windowId, residentId);
        double total = items.stream().mapToDouble(BasketItem::getTotalBasePrice).sum();
        total = Math.round(total * 100.0) / 100.0;

        List<BasketItemDto> dtos = items.stream().map(this::mapToDto).toList();
        return new ResidentBasketSummaryDto(windowId, residentId, total, items.size(), dtos);
    }

    public List<BasketItemDto> getWindowAllOrders(Long windowId) {
        return basketItemRepository.findByWindowId(windowId).stream()
                .map(this::mapToDto)
                .toList();
    }

    public BasketItemDto mapToDto(BasketItem item) {
        return new BasketItemDto(
                item.getId(),
                item.getWindowId(),
                item.getResidentId(),
                item.getResidentEmail(),
                item.getResidentName(),
                item.getCatalogItemId(),
                item.getCatalogItemName(),
                item.getCategory(),
                item.getUnit(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getTotalBasePrice()
        );
    }
}
