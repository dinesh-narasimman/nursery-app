package com.example.cartService.Controller;

import com.example.cartService.Modal.CartDto;
import com.example.cartService.Modal.CartItemQuantityDto;
import com.example.cartService.Modal.CartResponse;
import com.example.cartService.Modal.OrderResponse;
import com.example.cartService.Service.CartService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("cart")
public class CartController {

    @Autowired
    CartService cartService;

    @PostMapping("addToCart")
    public ResponseEntity<String> addToCart(
            @RequestHeader("X-USER-ID") Long userId,
            @RequestBody CartDto cartDto) {

        return new ResponseEntity<>(
                cartService.addToCart(userId, cartDto),
                HttpStatus.CREATED
        );
    }

    @GetMapping("getCart")
    public ResponseEntity<CartResponse> getCart(
            @RequestHeader("X-USER-ID") Long userId) {

        return new ResponseEntity<>(
                cartService.getCart(userId),
                HttpStatus.OK
        );
    }

    @PutMapping("updateItems/{productId}")
    public ResponseEntity<String> updateCartItemRequest(
            @RequestHeader("X-USER-ID") Long userId,
            @PathVariable Long productId,
            @RequestBody CartItemQuantityDto quantity) {

        return new ResponseEntity<>(
                cartService.updateCartItem(
                        userId,
                        productId,
                        quantity
                ),
                HttpStatus.OK
        );
    }

    @DeleteMapping("deleteItems/{productId}")
    public ResponseEntity<String> deleteCartItem(
            @RequestHeader("X-USER-ID") Long userId,
            @PathVariable Long productId) {

        return new ResponseEntity<>(
                cartService.deleteCartItem(userId, productId),
                HttpStatus.OK
        );
    }

    @PostMapping("checkout")
    public ResponseEntity<OrderResponse> checkout(
            @RequestHeader("X-USER-ID") Long userId) {

        return new ResponseEntity<>(
                cartService.checkout(userId),
                HttpStatus.OK
        );
    }

    @DeleteMapping("/clear/{userId}")
    public ResponseEntity<?> clearCart(
            @PathVariable Long userId) {

        cartService.clearCart(userId);

        return ResponseEntity.ok("Cart cleared");
    }
}
