package com.example.cartService.Feign;

import com.example.cartService.Exception.OrderServiceUnavailableException;
import feign.Response;
import feign.codec.ErrorDecoder;

public class OrderClientErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder defaultDecoder = new Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        switch (response.status()) {
            case 500:
            case 502:
            case 503:
                return new OrderServiceUnavailableException("OrderService is currently unavailable");
            default:
                return defaultDecoder.decode(methodKey, response);
        }
    }
}