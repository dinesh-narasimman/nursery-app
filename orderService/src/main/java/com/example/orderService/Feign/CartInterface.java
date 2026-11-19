package com.example.orderService.Feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "CARTSERVICE")
public interface CartInterface {

    @DeleteMapping("/cart/clear/{userId}")
    void clearCart(@PathVariable("userId") Long userId);
}