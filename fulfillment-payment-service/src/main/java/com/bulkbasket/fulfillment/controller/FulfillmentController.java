package com.bulkbasket.fulfillment.controller;

import com.bulkbasket.fulfillment.dto.PaymentDto.*;
import com.bulkbasket.fulfillment.service.FulfillmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/fulfillment")
public class FulfillmentController {

    private final FulfillmentService fulfillmentService;

    public FulfillmentController(FulfillmentService fulfillmentService) {
        this.fulfillmentService = fulfillmentService;
    }

    @PostMapping("/{windowId}/generate-invoices")
    public ResponseEntity<DeliveryResponse> generateInvoices(@PathVariable Long windowId) {
        return ResponseEntity.ok(fulfillmentService.generateInvoices(windowId));
    }

    @PatchMapping("/{windowId}/delivery-status")
    public ResponseEntity<DeliveryResponse> updateDeliveryStatus(
            @PathVariable Long windowId,
            @RequestBody DeliveryStatusUpdateRequest req) {
        return ResponseEntity.ok(fulfillmentService.updateDeliveryStatus(windowId, req));
    }

    @GetMapping("/{windowId}")
    public ResponseEntity<DeliveryResponse> getDelivery(@PathVariable Long windowId) {
        return ResponseEntity.ok(fulfillmentService.getDelivery(windowId));
    }
}
