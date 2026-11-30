package com.bulkbasket.fulfillment.consumer;

import com.bulkbasket.fulfillment.event.PriceLockedEvent;
import com.bulkbasket.fulfillment.service.FulfillmentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PriceLockedEventListener {

    private static final Logger log = LoggerFactory.getLogger(PriceLockedEventListener.class);
    private final FulfillmentService fulfillmentService;

    public PriceLockedEventListener(FulfillmentService fulfillmentService) {
        this.fulfillmentService = fulfillmentService;
    }

    @KafkaListener(topics = "bulk-basket.price-locked", groupId = "fulfillment-payment-group")
    public void handlePriceLocked(PriceLockedEvent event) {
        log.info("[KAFKA CONSUMER] Received PriceLockedEvent for windowId={} — generating prorated resident invoices asynchronously", event.getWindowId());
        try {
            fulfillmentService.generateInvoicesForWindow(event.getWindowId());
        } catch (Exception e) {
            log.error("[KAFKA CONSUMER] Error generating invoices for windowId={}: {}", event.getWindowId(), e.getMessage(), e);
            throw e;
        }
    }
}
