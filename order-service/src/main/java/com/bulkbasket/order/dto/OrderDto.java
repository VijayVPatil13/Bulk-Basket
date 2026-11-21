package com.bulkbasket.order.dto;

import com.bulkbasket.order.model.WindowStatus;
import java.time.LocalDateTime;
import java.util.List;

public class OrderDto {

    public record CreateWindowRequest(
            String title,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Double maxMarginPercent
    ) {}

    public record WindowResponse(
            Long id,
            String title,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Double maxMarginPercent,
            WindowStatus status,
            Double baselineGrandTotal,
            Double finalPrice,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            long participantCount,
            long totalItemsCount
    ) {}

    public record CatalogItemRequest(
            String name,
            String category,
            String unit,
            Double baseUnitPrice,
            String imageUrl,
            String description
    ) {}

    public record BasketItemRequest(
            Long windowId,
            Long catalogItemId,
            Integer quantity
    ) {}

    public record BasketItemDto(
            Long id,
            Long windowId,
            Long residentId,
            String residentEmail,
            String residentName,
            Long catalogItemId,
            String catalogItemName,
            String category,
            String unit,
            Double unitPrice,
            Integer quantity,
            Double totalBasePrice
    ) {}

    public record ResidentBasketSummaryDto(
            Long windowId,
            Long residentId,
            Double residentBaseTotal,
            int totalItemsCount,
            List<BasketItemDto> items
    ) {}

    public record ManifestItemDto(
            Long catalogItemId,
            String name,
            String category,
            String unit,
            Double unitBasePrice,
            int totalQuantity,
            Double totalBasePrice
    ) {}

    public record ConsolidatedManifestDto(
            Long windowId,
            String windowTitle,
            WindowStatus windowStatus,
            Double baselineGrandTotal,
            Double vendorTargetStartPrice,
            Double maxAcceptablePrice,
            int distinctSkuCount,
            int totalQuantitySum,
            List<ManifestItemDto> items
    ) {}

    public record ResidentShareDto(
            Long residentId,
            String residentEmail,
            String residentName,
            Double residentBaseTotal,
            Double proratedFinalShare,
            Double priceRatio,
            int itemCount,
            List<BasketItemDto> items
    ) {}

    public record StatusUpdateRequest(
            WindowStatus status,
            Double finalPrice
    ) {}

    public record LockPriceRequest(
            Double finalPrice
    ) {}

    public record NegotiationInitRequest(
            Long windowId,
            Double baselineGrandTotal,
            Double maxMarginPercent
    ) {}
}
