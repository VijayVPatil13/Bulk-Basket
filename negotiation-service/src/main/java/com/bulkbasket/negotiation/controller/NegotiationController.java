package com.bulkbasket.negotiation.controller;

import com.bulkbasket.negotiation.dto.NegotiationDto.*;
import com.bulkbasket.negotiation.service.NegotiationEngineService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/negotiations")
public class NegotiationController {

    private final NegotiationEngineService negotiationService;

    public NegotiationController(NegotiationEngineService negotiationService) {
        this.negotiationService = negotiationService;
    }

    @PostMapping("/initialize")
    public ResponseEntity<NegotiationStateResponse> initialize(@RequestBody InitRequest req) {
        return ResponseEntity.ok(negotiationService.initializeSession(req));
    }

    @GetMapping("/{windowId}")
    public ResponseEntity<NegotiationStateResponse> getNegotiationState(@PathVariable Long windowId) {
        return ResponseEntity.ok(negotiationService.getNegotiationState(windowId));
    }

    @PostMapping("/{windowId}/quote")
    public ResponseEntity<NegotiationStateResponse> submitQuote(
            @PathVariable Long windowId,
            @RequestBody QuoteRequest req) {
        return ResponseEntity.ok(negotiationService.submitQuote(windowId, req));
    }

    @PostMapping("/{windowId}/respond")
    public ResponseEntity<NegotiationStateResponse> respond(
            @PathVariable Long windowId,
            @RequestBody RespondRequest req) {
        return ResponseEntity.ok(negotiationService.respondToCounterOffer(windowId, req));
    }

    @PostMapping("/{windowId}/admin-finalize")
    public ResponseEntity<NegotiationStateResponse> adminFinalize(
            @PathVariable Long windowId,
            @RequestBody AdminFinalizeRequest req) {
        return ResponseEntity.ok(negotiationService.adminFinalize(windowId, req));
    }
}
