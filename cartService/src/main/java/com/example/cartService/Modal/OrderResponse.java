package com.example.cartService.Modal;

import lombok.Data;

@Data
public class OrderResponse {
    
    private long orderId;

    private Status status;

    private double totalPrice;
}
