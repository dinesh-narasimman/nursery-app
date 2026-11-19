package com.example.cartService.Feign;

import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;

public class OrderClientConfig {
    @Bean
    public ErrorDecoder errorDecoder() {
        return new OrderClientErrorDecoder();
    }
}