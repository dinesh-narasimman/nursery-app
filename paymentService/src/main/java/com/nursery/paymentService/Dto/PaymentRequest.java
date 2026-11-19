package com.nursery.paymentService.Dto;

import lombok.Data;

@Data
public class PaymentRequest {

    private Long userId;

    private Long orderId;

    private int amount;
}