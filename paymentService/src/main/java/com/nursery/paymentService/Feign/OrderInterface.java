package com.nursery.paymentService.Feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

@FeignClient(name = "ORDERSERVICE")
public interface OrderInterface {

    @PutMapping("/order/confirm/{orderId}")
    void confirmOrder(@PathVariable Long orderId);
}