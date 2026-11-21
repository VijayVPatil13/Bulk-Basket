package com.bulkbasket.order.controller;

import com.bulkbasket.order.dto.OrderDto.*;
import com.bulkbasket.order.service.WindowService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/windows")
public class WindowController {

    private final WindowService windowService;

    public WindowController(WindowService windowService) {
        this.windowService = windowService;
    }

    @PostMapping
    public ResponseEntity<WindowResponse> createWindow(@RequestBody CreateWindowRequest req) {
        return ResponseEntity.ok(windowService.createWindow(req));
    }

    @GetMapping
    public ResponseEntity<List<WindowResponse>> getAllWindows() {
        return ResponseEntity.ok(windowService.getAllWindows());
    }

    @GetMapping("/{windowId}")
    public ResponseEntity<WindowResponse> getWindowById(@PathVariable Long windowId) {
        return ResponseEntity.ok(windowService.getWindowById(windowId));
    }

    @PatchMapping("/{windowId}/status")
    public ResponseEntity<WindowResponse> updateStatus(
            @PathVariable Long windowId,
            @RequestBody StatusUpdateRequest req) {
        return ResponseEntity.ok(windowService.updateStatus(windowId, req));
    }

    @PostMapping("/{windowId}/status")
    public ResponseEntity<WindowResponse> updateStatusPost(
            @PathVariable Long windowId,
            @RequestBody StatusUpdateRequest req) {
        return ResponseEntity.ok(windowService.updateStatus(windowId, req));
    }

    @PostMapping("/{windowId}/lock-price")
    public ResponseEntity<WindowResponse> lockPrice(
            @PathVariable Long windowId,
            @RequestBody LockPriceRequest req) {
        return ResponseEntity.ok(windowService.lockPrice(windowId, req.finalPrice()));
    }

    @PatchMapping("/{windowId}/price-locked")
    public ResponseEntity<WindowResponse> priceLocked(
            @PathVariable Long windowId,
            @RequestBody LockPriceRequest req) {
        return ResponseEntity.ok(windowService.lockPrice(windowId, req.finalPrice()));
    }

    @PostMapping("/{windowId}/aggregate")
    public ResponseEntity<ConsolidatedManifestDto> aggregateWindow(@PathVariable Long windowId) {
        return ResponseEntity.ok(windowService.aggregateWindow(windowId));
    }

    @GetMapping("/{windowId}/manifest")
    public ResponseEntity<ConsolidatedManifestDto> getManifest(@PathVariable Long windowId) {
        return ResponseEntity.ok(windowService.getManifest(windowId));
    }

    @GetMapping("/{windowId}/prorated-shares")
    public ResponseEntity<List<ResidentShareDto>> getProratedShares(@PathVariable Long windowId) {
        return ResponseEntity.ok(windowService.getProratedShares(windowId));
    }
}
