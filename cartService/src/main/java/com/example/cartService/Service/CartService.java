package com.example.cartService.Service;

import com.example.cartService.Dao.CartItemRepo;
import com.example.cartService.Dao.CartRepo;
import com.example.cartService.Feign.OrderInterface;
import com.example.cartService.Feign.ProductInterface;
import com.example.cartService.Modal.*;

import jakarta.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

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

        Cart cart = cartRepo.findByUserId(userId)
                .orElse(new Cart());

        if (cart.getCartId() != 0) {
            List<CartItems> cartItems = cart.getCartItems();
            boolean newProduct = false;
            for (CartItems cartItem : cartItems) {
                if (Objects.equals(cartDto.getProductId(), cartItem.getProductId())) {
                    cartItem.setQuantity(cartItem.getQuantity() + cartDto.getQuantity());
                } else {
                    newProduct = true;
                    break;
                }
            }
            if (newProduct) {
                CartItems newItem = new CartItems();
                newItem.setQuantity(cartDto.getQuantity());
                newItem.setProductId(cartDto.getProductId());
                newItem.setCart(cart);
                cartItems.add(newItem);
            }
            cartRepo.save(cart);
        } else {
            Cart newCart = new Cart();
            newCart.setUserId(userId);
            CartItems cartItem = new CartItems();
            cartItem.setQuantity(cartDto.getQuantity());
            cartItem.setProductId(cartDto.getProductId());
            cartItem.setCart(newCart);
            ArrayList<CartItems> cartItems = new ArrayList<>();
            cartItems.add(cartItem);
            newCart.setCartItems(cartItems);

            cartRepo.save(newCart);
        }
        return "Added";
    }

    public CartResponse getCart(Long userId) {
        Cart cart = cartRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Cart not found for user: " + userId));

        CartResponse cartResponse = new CartResponse();
        cartResponse.setCartId(cart.getCartId());
        cartResponse.setItems(cart.getCartItems());
        Double totalPrice = 0.00;

        List<CartItems> cartItems = cart.getCartItems();

        for (CartItems item : cartItems) {
            double price = productInterface.getProduct(item.getProductId()).getBody().getPrice() * item.getQuantity();
            totalPrice += price;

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

    public String deleteCartItem(Long userId, Long productId) {

        Cart cart = cartRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Cart not found"));

        List<CartItems> items = cart.getCartItems();

        boolean removed = items.removeIf(item -> Objects.equals(item.getProductId(), productId));

        if (!removed) {
            cartRepo.delete(cart);
            return "Item not found";
        }

        cartRepo.save(cart);

        return "Deleted";
    }

    @Transactional
    public OrderResponse checkout(Long userId) {

        Cart cart = cartRepo.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Cart not found"));

        List<CartItems> cartItems = cart.getCartItems();

        if (cartItems == null || cartItems.isEmpty()) {
            throw new RuntimeException("Cart is empty");
        }

        // Convert cart → order
        List<OrderItemDto> orderItems = new ArrayList<>();
        for (CartItems cartItem : cartItems) {  
            OrderItemDto orderItem = new OrderItemDto();
            orderItem.setProductId(cartItem.getProductId());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItems.add(orderItem);
        }

        OrderDto request = new OrderDto();

        request.setOrderItems(orderItems);
        request.setStatus(Status.CREATED);

        // Call OrderService
        OrderResponse orderResponse = orderInterface.createOrder(userId,request).getBody();

        // Clear cart
        cart.getCartItems().clear();

        cartRepo.save(cart);

        return orderResponse;
    }
}
