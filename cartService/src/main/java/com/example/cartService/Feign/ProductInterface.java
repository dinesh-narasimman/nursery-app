package com.example.cartService.Feign;

import com.example.cartService.Modal.ProductDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "PRODUCTSERVICE", configuration = ProductClientConfig.class)
public interface ProductInterface {
    @GetMapping("product/getProducts/{id}")
    public ResponseEntity<ProductDto> getProduct(@PathVariable Long id);
}