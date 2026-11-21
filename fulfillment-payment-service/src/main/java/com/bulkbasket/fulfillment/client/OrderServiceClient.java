package com.bulkbasket.fulfillment.client;

import com.bulkbasket.fulfillment.dto.PaymentDto.ResidentShareDto;
import com.bulkbasket.fulfillment.dto.PaymentDto.StatusUpdateRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(name = "order-service")
public interface OrderServiceClient {

    @GetMapping("/api/windows/{windowId}/prorated-shares")
    List<ResidentShareDto> getProratedShares(@PathVariable("windowId") Long windowId);

    @PostMapping("/api/windows/{windowId}/status")
    void updateWindowStatus(@PathVariable("windowId") Long windowId, @RequestBody StatusUpdateRequest req);
}
