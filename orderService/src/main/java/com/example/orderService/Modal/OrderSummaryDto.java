package com.example.orderService.Modal;

import lombok.Data;

@Data
public class OrderSummaryDto {
    private Long orderId;
    private Long userId;
    private String status;
    private Double totalPrice;
}