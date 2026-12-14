package com.nursery.paymentService.Dto;

import lombok.Data;

@Data
public class OrderSummary {
    private Long orderId;
    private Long userId;
    private String status;
    private Double totalPrice;
}