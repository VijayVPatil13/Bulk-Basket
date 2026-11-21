package com.bulkbasket.fulfillment.dto;

import com.bulkbasket.fulfillment.model.DeliveryStatus;
import com.bulkbasket.fulfillment.model.InvoiceStatus;
import java.time.LocalDateTime;
import java.util.List;

public class PaymentDto {

    public record DeliveryStatusUpdateRequest(
            String status, // OUT_FOR_DELIVERY or DELIVERED_PENDING_PAYMENT
            String deliveryNotes
    ) {}

    public record DeliveryResponse(
            Long id,
            Long windowId,
            DeliveryStatus status,
            LocalDateTime dispatchedAt,
            LocalDateTime deliveredAt,
            LocalDateTime completedAt,
            String deliveryNotes,
            long totalInvoices,
            long paidInvoicesCount,
            long unpaidInvoicesCount,
            Double totalInvoicedAmount,
            Double totalCollectedAmount
    ) {}

    public record ResidentShareDto(
            Long residentId,
            String residentEmail,
            String residentName,
            Double residentBaseTotal,
            Double proratedFinalShare,
            Double priceRatio,
            int itemCount
    ) {}

    public record ResidentInvoiceDto(
            Long id,
            Long windowId,
            Long residentId,
            String residentEmail,
            String residentName,
            Double baseTotal,
            Double proratedFinalShare,
            Double priceRatio,
            InvoiceStatus status,
            LocalDateTime paidAt,
            String paymentReference,
            LocalDateTime createdAt
    ) {}

    public record StatusUpdateRequest(
            String status,
            Double finalPrice
    ) {}

    public record PayInvoiceResponse(
            String message,
            ResidentInvoiceDto invoice,
            boolean isWindowFullySettled
    ) {}
}
