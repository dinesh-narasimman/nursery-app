package com.nursery.paymentService.Dao;

import com.nursery.paymentService.Modal.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    Optional<Payment> findFirstByOrderIdAndStatusNot(Long orderId, String status);

    List<Payment> findByStatus(String status);
}