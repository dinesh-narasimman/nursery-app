package com.example.cartService.Feign;

import com.example.cartService.Exception.ProductServiceUnavailableException;
import feign.Response;
import feign.codec.ErrorDecoder;

public class ProductClientErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder defaultDecoder = new Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        switch (response.status()) {
            case 404:
                return defaultDecoder.decode(methodKey, response); // let getCart's own try/catch handle it
            case 500:
            case 502:
            case 503:
                return new ProductServiceUnavailableException("ProductService is currently unavailable");
            default:
                return defaultDecoder.decode(methodKey, response);
        }
    }
}