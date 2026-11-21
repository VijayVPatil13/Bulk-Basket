package com.bulkbasket.fulfillment.service;

import com.bulkbasket.fulfillment.client.OrderServiceClient;
import com.bulkbasket.fulfillment.dto.PaymentDto.*;
import com.bulkbasket.fulfillment.model.DeliveryStatus;
import com.bulkbasket.fulfillment.model.FulfillmentDelivery;
import com.bulkbasket.fulfillment.model.InvoiceStatus;
import com.bulkbasket.fulfillment.model.ResidentInvoice;
import com.bulkbasket.fulfillment.repository.FulfillmentDeliveryRepository;
import com.bulkbasket.fulfillment.repository.ResidentInvoiceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final ResidentInvoiceRepository invoiceRepository;
    private final FulfillmentDeliveryRepository deliveryRepository;
    private final OrderServiceClient orderServiceClient;

    public PaymentService(ResidentInvoiceRepository invoiceRepository,
                          FulfillmentDeliveryRepository deliveryRepository,
                          OrderServiceClient orderServiceClient) {
        this.invoiceRepository = invoiceRepository;
        this.deliveryRepository = deliveryRepository;
        this.orderServiceClient = orderServiceClient;
    }

    public List<ResidentInvoiceDto> getInvoicesForWindow(Long windowId) {
        return invoiceRepository.findByWindowId(windowId).stream()
                .map(this::mapToDto)
                .toList();
    }

    public List<ResidentInvoiceDto> getMyInvoices(Long residentId) {
        return invoiceRepository.findByResidentIdOrderByCreatedAtDesc(residentId).stream()
                .map(this::mapToDto)
                .toList();
    }

    @Transactional
    public PayInvoiceResponse payInvoice(Long invoiceId, Long callingResidentId) {
        ResidentInvoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found: " + invoiceId));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            return new PayInvoiceResponse("Invoice is already paid", mapToDto(invoice), false);
        }

        Long windowId = invoice.getWindowId();
        FulfillmentDelivery delivery = deliveryRepository.findByWindowId(windowId)
                .orElseThrow(() -> new IllegalStateException("Delivery record not found for windowId: " + windowId));

        if (delivery.getStatus() != DeliveryStatus.DELIVERED_PENDING_PAYMENT && delivery.getStatus() != DeliveryStatus.COMPLETED) {
            throw new IllegalStateException("Payment can only be made once the bulk order has been delivered! Current status: " + delivery.getStatus());
        }

        String paymentRef = "PAY-BB-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaidAt(LocalDateTime.now());
        invoice.setPaymentReference(paymentRef);
        ResidentInvoice savedInvoice = invoiceRepository.save(invoice);

        // Check if all invoices for this window are now paid
        long unpaidCount = invoiceRepository.countByWindowIdAndStatus(windowId, InvoiceStatus.UNPAID);
        boolean isWindowFullySettled = (unpaidCount == 0);

        if (isWindowFullySettled) {
            log.info("All resident invoices paid for windowId {}. Marking window COMPLETED!", windowId);
            delivery.setStatus(DeliveryStatus.COMPLETED);
            delivery.setCompletedAt(LocalDateTime.now());
            deliveryRepository.save(delivery);

            boolean completedSynced = false;
            try {
                orderServiceClient.updateWindowStatus(windowId, new StatusUpdateRequest("COMPLETED", null));
                completedSynced = true;
            } catch (Exception e) {
                log.warn("Could not notify order-service of COMPLETED status: {}. Attempting fallback...", e.getMessage());
            }

            if (!completedSynced) {
                try {
                    org.springframework.web.client.RestClient restClient = org.springframework.web.client.RestClient.create();
                    restClient.post()
                            .uri("http://order-service:8082/api/windows/{windowId}/status", windowId)
                            .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                            .body(new StatusUpdateRequest("COMPLETED", null))
                            .retrieve()
                            .toBodilessEntity();
                    log.info("Successfully synced COMPLETED status with order-service via direct RestClient");
                } catch (Exception e2) {
                    log.error("Direct fallback to order-service COMPLETED status update failed: {}", e2.getMessage());
                }
            }
        }

        return new PayInvoiceResponse(
                "Payment successful. Invoice settled.",
                mapToDto(savedInvoice),
                isWindowFullySettled
        );
    }

    public ResidentInvoiceDto mapToDto(ResidentInvoice inv) {
        return new ResidentInvoiceDto(
                inv.getId(),
                inv.getWindowId(),
                inv.getResidentId(),
                inv.getResidentEmail(),
                inv.getResidentName(),
                inv.getBaseTotal(),
                inv.getProratedFinalShare(),
                inv.getPriceRatio(),
                inv.getStatus(),
                inv.getPaidAt(),
                inv.getPaymentReference(),
                inv.getCreatedAt()
        );
    }
}
