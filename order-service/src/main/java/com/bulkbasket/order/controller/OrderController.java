package com.bulkbasket.order.controller;

import com.bulkbasket.order.dto.OrderDto.*;
import com.bulkbasket.order.service.BasketService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final BasketService basketService;

    public OrderController(BasketService basketService) {
        this.basketService = basketService;
    }

    @PostMapping("/basket")
    public ResponseEntity<BasketItemDto> updateBasketItem(
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-User-Email", required = false) String userEmailHeader,
            @RequestHeader(value = "X-User-Name", required = false) String userNameHeader,
            @RequestBody BasketItemRequest req) {

        Long residentId = parseResidentId(userIdHeader);
        String residentEmail = (userEmailHeader != null && !userEmailHeader.isBlank())
                ? userEmailHeader
                : "resident" + residentId + "@bulkbasket.com";
        String residentName = (userNameHeader != null && !userNameHeader.isBlank())
                ? userNameHeader
                : residentEmail;

        BasketItemDto result = basketService.updateBasketItem(residentId, residentEmail, residentName, req);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/basket/{windowId}")
    public ResponseEntity<ResidentBasketSummaryDto> getMyBasket(
            @PathVariable Long windowId,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {

        Long residentId = parseResidentId(userIdHeader);
        return ResponseEntity.ok(basketService.getResidentBasket(windowId, residentId));
    }

    @GetMapping("/window/{windowId}/all")
    public ResponseEntity<List<BasketItemDto>> getAllOrdersForWindow(@PathVariable Long windowId) {
        return ResponseEntity.ok(basketService.getWindowAllOrders(windowId));
    }

    private Long parseResidentId(String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing or invalid X-User-Id header");
        }
        try {
            return Long.parseLong(userIdHeader.trim());
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Malformed X-User-Id header: " + userIdHeader);
        }
    }
}
