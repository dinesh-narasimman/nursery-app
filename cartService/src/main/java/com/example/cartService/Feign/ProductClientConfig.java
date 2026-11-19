package com.example.cartService.Feign;

import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;

public class ProductClientConfig {
    @Bean
    public ErrorDecoder errorDecoder() {
        return new ProductClientErrorDecoder();
    }
}