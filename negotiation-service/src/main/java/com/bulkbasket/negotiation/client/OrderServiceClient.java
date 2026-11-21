package com.bulkbasket.negotiation.client;

import com.bulkbasket.negotiation.dto.NegotiationDto.LockPriceRequest;
import com.bulkbasket.negotiation.dto.NegotiationDto.StatusUpdateRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "order-service")
public interface OrderServiceClient {

    @PostMapping("/api/windows/{windowId}/lock-price")
    void lockPrice(@PathVariable("windowId") Long windowId, @RequestBody LockPriceRequest req);

    @PostMapping("/api/windows/{windowId}/status")
    void updateWindowStatus(@PathVariable("windowId") Long windowId, @RequestBody StatusUpdateRequest req);
}
