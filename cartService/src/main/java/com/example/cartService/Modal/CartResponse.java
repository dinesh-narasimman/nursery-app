package com.example.cartService.Modal;

import lombok.Data;

import java.util.List;

@Data
public class CartResponse{
    private Long cartId;
    private List<CartItems> items;
    private Double totalAmount;
}
