package com.nursery.paymentService.Dao;

import com.nursery.paymentService.Modal.PaymentRefund;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PaymentRefundRepository extends JpaRepository<PaymentRefund, Long> {
    Optional<PaymentRefund> findByPaymentId(Long paymentId);
}