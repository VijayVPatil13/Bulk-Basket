package com.bulkbasket.negotiation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@FeignClient(name = "fulfillment-payment-service")
public interface FulfillmentClient {

    @PostMapping("/api/fulfillment/{windowId}/generate-invoices")
    void generateInvoices(@PathVariable("windowId") Long windowId);
}
