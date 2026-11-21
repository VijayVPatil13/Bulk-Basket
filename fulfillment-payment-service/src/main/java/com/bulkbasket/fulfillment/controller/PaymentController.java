package com.bulkbasket.fulfillment.controller;

import com.bulkbasket.fulfillment.dto.PaymentDto.*;
import com.bulkbasket.fulfillment.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/window/{windowId}")
    public ResponseEntity<List<ResidentInvoiceDto>> getInvoicesForWindow(@PathVariable Long windowId) {
        return ResponseEntity.ok(paymentService.getInvoicesForWindow(windowId));
    }

    @GetMapping("/my-invoices")
    public ResponseEntity<List<ResidentInvoiceDto>> getMyInvoices(
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {
        Long residentId = (userIdHeader != null && !userIdHeader.isBlank()) ? Long.parseLong(userIdHeader) : 1L;
        return ResponseEntity.ok(paymentService.getMyInvoices(residentId));
    }

    @PostMapping("/{invoiceId}/pay")
    public ResponseEntity<PayInvoiceResponse> payInvoice(
            @PathVariable Long invoiceId,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {
        Long callingUserId = (userIdHeader != null && !userIdHeader.isBlank()) ? Long.parseLong(userIdHeader) : 1L;
        return ResponseEntity.ok(paymentService.payInvoice(invoiceId, callingUserId));
    }
}
