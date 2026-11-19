package com.example.productService.Service;

import com.example.productService.Dao.ProductRepo;
import com.example.productService.Exception.ProductNotFoundException;
import com.example.productService.Model.Products;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
@Slf4j
@Service
public class ProductService {

    @Autowired
    ProductRepo productRepo;

    public Products getProduct(Long id) {

        Optional<Products> product = productRepo.findById(id);

        return product.orElseThrow(() ->
                new ProductNotFoundException(
                        "Product not found with id: " + id
                )
        );
    }

    public List<Products> getAllProducts() {
        return productRepo.findAll();
    }

    public void addProduct(Products product) {
        Products saved = productRepo.save(product);
        log.info("Product created: id={}, name={}", saved.getProductId(), saved.getName());
    }

    public void deleteProduct(Long id) {
        Products product = productRepo.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("Product not found with id: " + id));
        productRepo.delete(product);
        log.info("Product deleted: id={}, name={}", id, product.getName());
    }

    public List<Products> getProductByCategory(String category) {
        ArrayList<Products> products=  productRepo.findByCategory(category);
        return products;

    }

    public void updateProduct(Long id, Products product) {
        Products existing= productRepo.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("Product not found with id: " + id));
        int oldStock = existing.getStock();
        existing.setCategory(product.getCategory());
        existing.setName(product.getName());
        existing.setDescription(product.getDescription());
        existing.setPrice(product.getPrice());
        existing.setStock(product.getStock());

        productRepo.save(existing);
        log.info("Product updated: id={}, name={}, oldStock={}, newStock={}",
                id, existing.getName(), oldStock, existing.getStock());
    }

    public List<Products> getProducts(List<Long> productIds) {
        List<Products> products = new ArrayList<>();

        for (Long id : productIds) {
            productRepo.findById(id).ifPresent(products::add);
        }

        return products;
    }
}
