package com.bulkbasket.order.client;

import com.bulkbasket.order.dto.OrderDto.NegotiationInitRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "negotiation-service")
public interface NegotiationClient {

    @PostMapping("/api/negotiations/initialize")
    void initializeNegotiation(@RequestBody NegotiationInitRequest request);
}
