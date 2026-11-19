package com.example.productService.Controller;

import com.example.productService.Exception.ErrorResponse;
import com.example.productService.Model.Products;
import com.example.productService.Service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("product")
public class ProductController {

    @Autowired
    ProductService productService;

    @Operation(summary = "Get a product by ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Product found",
                    content = @Content(schema = @Schema(implementation = Products.class))),
            @ApiResponse(responseCode = "404", description = "Product not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("getProducts/{id}")
    public ResponseEntity<Products> getProduct(@PathVariable Long id) {
        return new ResponseEntity<>(productService.getProduct(id), HttpStatus.OK);
    }

    @GetMapping("getAllProducts")
    public ResponseEntity<List<Products>> getProduct() {
        return new ResponseEntity<>(productService.getAllProducts(), HttpStatus.OK);
    }

    @PostMapping("getProducts")
    public ResponseEntity<List<Products>> getProduct(@RequestBody List<Long> productIds) {
        return new ResponseEntity<>(productService.getProducts(productIds), HttpStatus.OK);
    }

    @Operation(summary = "Add a new product")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Product created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("addProduct")
    public ResponseEntity<String> addProduct(
            @Valid @RequestBody Products product) {

        productService.addProduct(product);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body("Added");
    }

    @DeleteMapping("deleteProduct/{id}")
    public ResponseEntity<String> deleteProduct(@PathVariable Long id)
    {
        productService.deleteProduct(id);
        return new ResponseEntity<>("Deleted", HttpStatus.OK);
    }

    @GetMapping("getProduct")
    public ResponseEntity<List<Products>> getProductByCategory(@RequestParam String category)
    {
        return new ResponseEntity<>(productService.getProductByCategory(category),HttpStatus.OK);
    }
    @GetMapping("getProduct/{category}")
    public ResponseEntity<List<Products>> getProductByCategoryPath(@PathVariable String category)
    {
        return new ResponseEntity<>(productService.getProductByCategory(category),HttpStatus.OK);
    }

    @PutMapping("update/{id}")
    public ResponseEntity<String> updateProduct(@PathVariable Long id, @RequestBody Products product )
    {
        productService.updateProduct(id,product);
        return new ResponseEntity<>("Updated",HttpStatus.OK);
    }

}