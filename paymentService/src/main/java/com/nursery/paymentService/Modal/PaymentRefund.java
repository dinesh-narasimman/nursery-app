package com.nursery.paymentService.Modal;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "payment_refund")
public class PaymentRefund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long paymentId;

    private String razorpayPaymentId;
    private String razorpayRefundId;
    private int amount;
    private String status;   // REQUESTED, ISSUED, FAILED
    private String reason;
    private String note;
    private LocalDateTime createdAt;
}