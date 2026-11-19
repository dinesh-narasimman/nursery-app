package com.example.orderService.Feign;

import com.example.orderService.Exception.ProductNotFoundException;
import com.example.orderService.Exception.ProductServiceUnavailableException;
import feign.Response;
import feign.codec.ErrorDecoder;

public class ProductClientErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder defaultDecoder = new Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        switch (response.status()) {
            case 404:
                return new ProductNotFoundException("One or more products do not exist");
            case 500:
            case 502:
            case 503:
                return new ProductServiceUnavailableException("ProductService is currently unavailable");
            default:
                return defaultDecoder.decode(methodKey, response);
        }
    }
}