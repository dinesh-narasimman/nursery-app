package com.nursery.paymentService.Feign;

import com.nursery.paymentService.Dto.OrderSummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

@FeignClient(name = "ORDERSERVICE")
public interface OrderInterface {

    @PutMapping("/order/confirm/{orderId}")
    void confirmOrder(@PathVariable Long orderId);

    @PutMapping("/order/cancel/{orderId}")
    void cancelOrder(@PathVariable Long orderId);

    @GetMapping("/order/internal/summary/{orderId}")
    OrderSummary getOrderSummary(@PathVariable Long orderId);
}