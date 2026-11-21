package com.bulkbasket.negotiation.dto;

import com.bulkbasket.negotiation.model.NegotiationStatus;
import com.bulkbasket.negotiation.model.RoundAction;
import java.time.LocalDateTime;
import java.util.List;

public class NegotiationDto {

    public record InitRequest(
            Long windowId,
            Double baselineGrandTotal,
            Double maxMarginPercent
    ) {}

    public record QuoteRequest(
            Double vendorPrice
    ) {}

    public record RespondRequest(
            String action // ACCEPT or REJECT
    ) {}

    public record AdminFinalizeRequest(
            Double finalPrice
    ) {}

    public record StatusUpdateRequest(
            String status,
            Double finalPrice
    ) {}

    public record LockPriceRequest(
            Double finalPrice
    ) {}

    public record RoundAuditDto(
            Long id,
            Long windowId,
            Integer attemptNumber,
            Double counterOfferAmount,
            RoundAction vendorAction,
            LocalDateTime actionTime,
            String notes,
            LocalDateTime createdAt
    ) {}

    public record NegotiationStateResponse(
            Long id,
            Long windowId,
            Double baselineGrandTotal,
            Double vendorTargetStartPrice,
            Double maxAcceptablePrice,
            Double maxMarginPercent,
            Double maxMarginCap,
            Double vendorInitialPrice,
            Double spreadDelta,
            Integer currentAttempt,
            Double currentCounterOffer,
            NegotiationStatus status,
            Double finalPrice,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            List<RoundAuditDto> auditHistory
    ) {}
}
