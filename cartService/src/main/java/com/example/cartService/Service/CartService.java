package com.example.cartService.Service;

import com.example.cartService.Dao.CartItemRepo;
import com.example.cartService.Dao.CartRepo;
import com.example.cartService.Exception.CartNotFoundException;
import com.example.cartService.Exception.EmptyCartException;
import com.example.cartService.Feign.OrderInterface;
import com.example.cartService.Feign.ProductInterface;
import com.example.cartService.Modal.*;

import jakarta.transaction.Transactional;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
public class CartService {

    @Autowired
    CartRepo cartRepo;

    @Autowired
    CartItemRepo cartItemsRepo;

    @Autowired
    ProductInterface productInterface;

    @Autowired
    OrderInterface orderInterface;

    public String addToCart(Long userId, CartDto cartDto) {

        Optional<Cart> existingCart = cartRepo.findByUserId(userId);

        Cart cart = existingCart.orElseGet(() -> {
            Cart newCart = new Cart();
            newCart.setUserId(userId);
            newCart.setCartItems(new ArrayList<>());
            return newCart;
        });

        Optional<CartItems> matchingItem = cart.getCartItems().stream()
                .filter(item -> Objects.equals(item.getProductId(), cartDto.getProductId()))
                .findFirst();

        if (matchingItem.isPresent()) {
            CartItems item = matchingItem.get();
            item.setQuantity(item.getQuantity() + cartDto.getQuantity());
        } else {
            CartItems newItem = new CartItems();
            newItem.setProductId(cartDto.getProductId());
            newItem.setQuantity(cartDto.getQuantity());
            newItem.setCart(cart);
            cart.getCartItems().add(newItem);
        }

        cartRepo.save(cart);
        log.info("Cart updated: userId={}, productId={}, quantity={}",
                userId, cartDto.getProductId(), cartDto.getQuantity());
        return "Added";
    }

    public CartResponse getCart(Long userId) {
        Optional<Cart> cartOptional = cartRepo.findByUserId(userId);

        if (cartOptional.isEmpty()) {
            return new CartResponse();
        }

        Cart cart = cartOptional.get();
        CartResponse cartResponse = new CartResponse();
        cartResponse.setCartId(cart.getCartId());
        cartResponse.setItems(cart.getCartItems());

        double totalPrice = 0.00;

        for (CartItems item : cart.getCartItems()) {
            try {
                ProductDto product = productInterface.getProduct(item.getProductId()).getBody();
                if (product != null) {
                    totalPrice += product.getPrice() * item.getQuantity();
                }
            } catch (Exception e) {
                log.warn("Could not price cart item, productId={}, userId={} - {}",
                        item.getProductId(), userId, e.getMessage());
                // Continue pricing the rest of the cart rather than failing the whole response
            }
        }

        cartResponse.setTotalAmount(totalPrice);
        return cartResponse;
    }
    public String updateCartItem(Long userId, Long productId, CartItemQuantityDto quantityDto) {
        Cart cart = cartRepo.findByUserId(userId)
                .orElse(new Cart());

        List<CartItems> items = cart.getCartItems();
        for (CartItems item : items) {
            if (Objects.equals(item.getProductId(), productId)) {
                item.setQuantity(quantityDto.getQuantity());
                break;
            }
        }
        cartRepo.save(cart);
        return "Updated";
    }

    @Transactional
    public OrderResponse checkout(Long userId) {

        Cart cart = cartRepo.findByUserId(userId)
                .orElseThrow(() -> new CartNotFoundException("Cart not found for user: " + userId));

        List<CartItems> cartItems = cart.getCartItems();

        if (cartItems == null || cartItems.isEmpty()) {
            throw new EmptyCartException("Cannot checkout an empty cart");
        }
        List<OrderItemDto> orderItems = new ArrayList<>();
        for (CartItems cartItem : cartItems) {
            OrderItemDto orderItem = new OrderItemDto();
            orderItem.setProductId(cartItem.getProductId());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItems.add(orderItem);
        }

        OrderDto request = new OrderDto();
        request.setOrderItems(orderItems);
        request.setStatus(Status.PAYMENT_PENDING); // CartService's own Status enum value

        OrderResponse orderResponse;
        try {
            orderResponse = orderInterface.createOrder(userId, request).getBody();
        } catch (Exception e) {
            log.error("Checkout failed calling OrderService: userId={}", userId, e);
            throw e; // cart is NOT cleared - user can safely retry checkout
        }

        // Only clear the cart once we know the order was actually created
        cart.getCartItems().clear();
        cartRepo.save(cart);

        log.info("Checkout complete: userId={}, orderId={}",
                userId, orderResponse != null ? orderResponse.getOrderId() : null);

        return orderResponse;
    }

    @Transactional
    public String deleteCartItem(Long userId, Long productId) {

        Cart cart = cartRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Cart not found"));

        List<CartItems> items = cart.getCartItems();

        boolean removed = items.removeIf(
                item -> Objects.equals(item.getProductId(), productId)
        );

        if (!removed) {
            return "Item not found";
        }

        if (items.isEmpty()) {
            cartRepo.delete(cart);
            return "Item deleted and cart removed";
        }

        return "Deleted";
    }
    @Transactional
    public void clearCart(Long userId) {

        Cart cart = cartRepo.findByUserId(userId)
                .orElse(null);

        if (cart != null) {
            cartRepo.delete(cart);
        }
    }
}
