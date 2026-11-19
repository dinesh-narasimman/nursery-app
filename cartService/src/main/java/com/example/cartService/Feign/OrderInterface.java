package com.example.cartService.Feign;

import com.example.cartService.Modal.OrderDto;
import com.example.cartService.Modal.OrderResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "ORDERSERVICE", configuration = OrderClientConfig.class)
public interface OrderInterface {
    @PostMapping("/order/createOrder")
    public ResponseEntity<OrderResponse> createOrder(@RequestHeader("X-USER-ID") Long userId, @RequestBody OrderDto orderDto);
}