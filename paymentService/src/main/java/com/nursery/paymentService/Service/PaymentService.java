package com.nursery.paymentService.Service;

import com.nursery.paymentService.Dao.PaymentRepository;
import com.nursery.paymentService.Dto.VerifyPaymentRequest;
import com.nursery.paymentService.Exception.PaymentAlreadyCompletedException;
import com.nursery.paymentService.Feign.OrderInterface;
import com.nursery.paymentService.Modal.Payment;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.Utils;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
public class PaymentService {

    private static final String STATUS_CREATED = "CREATED";
    private static final String STATUS_PAID = "PAID";
    private static final String STATUS_FAILED = "FAILED";
    private static final String STATUS_PAID_ORDER_PENDING = "PAID_ORDER_CONFIRM_PENDING";

    private final RazorpayClient razorpayClient;
    private final PaymentRepository paymentRepository;
    private final OrderInterface orderInterface;

    @Value("${razorpay.key.secret}")
    private String razorpayKeySecret;

    public PaymentService(
            RazorpayClient razorpayClient,
            PaymentRepository paymentRepository,
            OrderInterface orderInterface) {

        this.razorpayClient = razorpayClient;
        this.paymentRepository = paymentRepository;
        this.orderInterface = orderInterface;
    }

    // =====================================================
    // CREATE PAYMENT (idempotent per order)
    // =====================================================

    public Payment createPayment(Long userId, Long orderId, int amount) throws Exception {

        // Idempotency check: is there already a live (non-failed) payment for this order?
        var existing = paymentRepository.findFirstByOrderIdAndStatusNot(orderId, STATUS_FAILED);
        if (existing.isPresent()) {
            return resolveExistingPayment(existing.get());
        }

        // Razorpay expects amount in paise
        int amountInPaise = amount * 100;

        JSONObject options = new JSONObject();
        options.put("amount", amountInPaise);
        options.put("currency", "INR");
        options.put("receipt", "order_" + orderId);

        Order razorpayOrder = razorpayClient.orders.create(options);

        Payment payment = new Payment();
        payment.setUserId(userId);
        payment.setOrderId(orderId);
        payment.setRazorpayOrderId(razorpayOrder.get("id"));
        payment.setAmount(amount);
        payment.setCurrency("INR");
        payment.setStatus(STATUS_CREATED);
        payment.setCreatedAt(LocalDateTime.now());

        try {
            Payment saved = paymentRepository.save(payment);
            log.info("Payment created: paymentId={}, orderId={}, razorpayOrderId={}",
                    saved.getPaymentId(), orderId, saved.getRazorpayOrderId());
            return saved;

        } catch (DataIntegrityViolationException e) {
            // A concurrent request for the same order won the race; the unique index rejected ours
            log.warn("Concurrent payment creation detected: orderId={}, returning the existing record", orderId);
            Payment winner = paymentRepository
                    .findFirstByOrderIdAndStatusNot(orderId, STATUS_FAILED)
                    .orElseThrow(() -> e);
            return resolveExistingPayment(winner);
        }
    }

    // CREATED -> reuse it (same Razorpay order, user can reopen checkout)
    // PAID / PAID_ORDER_CONFIRM_PENDING -> reject, the order is already paid
    private Payment resolveExistingPayment(Payment existing) {
        if (STATUS_CREATED.equals(existing.getStatus())) {
            log.info("Reusing existing payment: paymentId={}, orderId={}",
                    existing.getPaymentId(), existing.getOrderId());
            return existing;
        }
        throw new PaymentAlreadyCompletedException(
                "Payment already completed for order " + existing.getOrderId());
    }

    // =====================================================
    // VERIFY PAYMENT (idempotent, survives order-service failure)
    // =====================================================

    public Payment verifyPayment(VerifyPaymentRequest request) throws Exception {

        if (request.getRazorpayOrderId() == null
                || request.getRazorpayPaymentId() == null
                || request.getRazorpaySignature() == null) {
            throw new IllegalArgumentException("Missing Razorpay payment verification details");
        }

        Payment payment = paymentRepository
                .findByRazorpayOrderId(request.getRazorpayOrderId())
                .orElseThrow(() -> new IllegalArgumentException("Payment record not found"));

        if (!payment.getOrderId().equals(request.getOrderId())) {
            throw new IllegalArgumentException("Order ID does not match");
        }

        // Idempotency: a repeated verify call must not re-process or re-confirm the order
        if (STATUS_PAID.equals(payment.getStatus())
                || STATUS_PAID_ORDER_PENDING.equals(payment.getStatus())) {
            log.info("Duplicate verify call ignored: paymentId={}, orderId={}, status={}",
                    payment.getPaymentId(), payment.getOrderId(), payment.getStatus());
            return payment;
        }

        JSONObject attributes = new JSONObject();
        attributes.put("razorpay_order_id", request.getRazorpayOrderId());
        attributes.put("razorpay_payment_id", request.getRazorpayPaymentId());
        attributes.put("razorpay_signature", request.getRazorpaySignature());

        boolean signatureValid = Utils.verifyPaymentSignature(attributes, razorpayKeySecret);

        if (!signatureValid) {
            payment.setStatus(STATUS_FAILED);
            paymentRepository.save(payment);
            log.warn("Invalid payment signature: paymentId={}, orderId={}",
                    payment.getPaymentId(), payment.getOrderId());
            throw new IllegalArgumentException("Invalid Razorpay payment signature");
        }

        payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
        payment.setStatus(STATUS_PAID);
        Payment savedPayment = paymentRepository.save(payment);

        log.info("Payment verified: paymentId={}, orderId={}",
                savedPayment.getPaymentId(), savedPayment.getOrderId());

        // The money is captured. A failure below must NOT turn this into an error for the client.
        try {
            orderInterface.confirmOrder(savedPayment.getOrderId());
        } catch (Exception e) {
            savedPayment.setStatus(STATUS_PAID_ORDER_PENDING);
            savedPayment = paymentRepository.save(savedPayment);
            log.error("Payment captured but order confirmation failed, needs reconciliation: "
                            + "paymentId={}, orderId={}",
                    savedPayment.getPaymentId(), savedPayment.getOrderId(), e);
        }

        return savedPayment;
    }
}