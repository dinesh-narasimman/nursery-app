package com.nursery.paymentService.Modal;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;

    private Long userId;

    private Long orderId;

    private String razorpayOrderId;

    private String razorpayPaymentId;
    private Long amountPaise;
    private int amount;

    private String currency;

    private String status;

    private LocalDateTime createdAt;

    private Integer reconcileAttempts;
    private LocalDateTime lastReconcileAt;
    private String reconcileNote;
}
