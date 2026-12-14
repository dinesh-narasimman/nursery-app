package com.nursery.paymentService.Service;

import com.nursery.paymentService.Dao.PaymentRepository;
import com.nursery.paymentService.Dao.ProcessedWebhookEventRepository;
import com.nursery.paymentService.Dto.OrderSummary;
import com.nursery.paymentService.Dto.VerifyPaymentRequest;
import com.nursery.paymentService.Exception.InvalidPaymentStateException;
import com.nursery.paymentService.Exception.PaymentAlreadyCompletedException;
import com.nursery.paymentService.Feign.OrderInterface;
import com.nursery.paymentService.Modal.Payment;
import com.nursery.paymentService.Modal.ProcessedWebhookEvent;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.Utils;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

@Slf4j
@Service
public class PaymentService {

    public static final String STATUS_CREATED = "CREATED";
    public static final String STATUS_PAID = "PAID";
    public static final String STATUS_FAILED = "FAILED";
    public static final String STATUS_PAID_ORDER_PENDING = "PAID_ORDER_CONFIRM_PENDING";
    public static final String STATUS_NEEDS_REVIEW = "NEEDS_REVIEW";

    public static final String STATUS_REFUND_REQUESTED = "REFUND_REQUESTED";
    public static final String STATUS_REFUNDED = "REFUNDED";
    public static final String STATUS_REFUND_FAILED = "REFUND_FAILED";

    private final RazorpayClient razorpayClient;
    private final PaymentRepository paymentRepository;
    private final OrderInterface orderInterface;
    private final ProcessedWebhookEventRepository webhookEventRepository;
    private final TransactionTemplate transactionTemplate;

    @Value("${razorpay.key.secret}")
    private String razorpayKeySecret;

    @Value("${razorpay.webhook.secret}")
    private String webhookSecret;

    public PaymentService(
            RazorpayClient razorpayClient,
            PaymentRepository paymentRepository,
            OrderInterface orderInterface,
            ProcessedWebhookEventRepository webhookEventRepository,
            TransactionTemplate transactionTemplate) {

        this.razorpayClient = razorpayClient;
        this.paymentRepository = paymentRepository;
        this.orderInterface = orderInterface;
        this.webhookEventRepository = webhookEventRepository;
        this.transactionTemplate = transactionTemplate;
    }

    // ---------------------------------------------------------
    // CREATE PAYMENT (idempotent per order)
    // ---------------------------------------------------------
    public Payment createPayment(Long userId, Long orderId) throws Exception {

        OrderSummary order = loadOrderForPayment(userId, orderId);

        long amountPaise = Math.round(order.getTotalPrice() * 100);
        if (amountPaise <= 0) {
            throw new IllegalArgumentException("Order total must be greater than zero");
        }

        var existing = paymentRepository.findFirstByOrderIdAndStatusNot(orderId, STATUS_FAILED);
        if (existing.isPresent()) {
            return resolveExistingPayment(existing.get());
        }

        JSONObject options = new JSONObject();
        options.put("amount", amountPaise);
        options.put("currency", "INR");
        options.put("receipt", "order_" + orderId);

        Order razorpayOrder = razorpayClient.orders.create(options);

        Payment payment = new Payment();
        payment.setUserId(userId);
        payment.setOrderId(orderId);
        payment.setRazorpayOrderId(razorpayOrder.get("id"));
        payment.setAmountPaise(amountPaise);
        payment.setAmount((int) Math.round(order.getTotalPrice()));   // legacy whole-rupee field
        payment.setCurrency("INR");
        payment.setStatus(STATUS_CREATED);
        payment.setCreatedAt(LocalDateTime.now());

        try {
            Payment saved = paymentRepository.save(payment);
            log.info("Payment created: paymentId={}, orderId={}, amountPaise={}, razorpayOrderId={}",
                    saved.getPaymentId(), orderId, amountPaise, saved.getRazorpayOrderId());
            return saved;
        } catch (DataIntegrityViolationException e) {
            log.warn("Concurrent payment creation for orderId={}, returning existing record", orderId);
            Payment winner = paymentRepository
                    .findFirstByOrderIdAndStatusNot(orderId, STATUS_FAILED)
                    .orElseThrow(() -> e);
            return resolveExistingPayment(winner);
        }
    }

    private OrderSummary loadOrderForPayment(Long userId, Long orderId) {
        OrderSummary order;
        try {
            order = orderInterface.getOrderSummary(orderId);
        } catch (FeignException.NotFound e) {
            throw new IllegalArgumentException("Order not found");
        }

        // Same message for "not yours" as for "doesn't exist", so nobody can probe other users' orders
        if (order == null || !userId.equals(order.getUserId())) {
            throw new IllegalArgumentException("Order not found");
        }

        switch (order.getStatus()) {
            case "PAYMENT_PENDING" -> { }
            case "CONFIRMED" -> throw new PaymentAlreadyCompletedException(
                    "Order " + orderId + " is already paid");
            default -> throw new InvalidPaymentStateException(
                    "Order " + orderId + " is " + order.getStatus() + " and cannot be paid");
        }
        return order;
    }

    private Payment resolveExistingPayment(Payment existing) {
        if (STATUS_CREATED.equals(existing.getStatus())) {
            log.info("Reusing existing payment: paymentId={}, orderId={}",
                    existing.getPaymentId(), existing.getOrderId());
            return existing;
        }
        throw new PaymentAlreadyCompletedException(
                "Payment already completed for order " + existing.getOrderId());
    }

    // ---------------------------------------------------------
    // VERIFY PAYMENT (frontend-initiated)
    // ---------------------------------------------------------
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

        if (isAlreadyPaid(payment)) {
            log.info("Duplicate verify call ignored: paymentId={}, status={}",
                    payment.getPaymentId(), payment.getStatus());
            return payment;
        }

        JSONObject attributes = new JSONObject();
        attributes.put("razorpay_order_id", request.getRazorpayOrderId());
        attributes.put("razorpay_payment_id", request.getRazorpayPaymentId());
        attributes.put("razorpay_signature", request.getRazorpaySignature());

        if (!Utils.verifyPaymentSignature(attributes, razorpayKeySecret)) {
            payment.setStatus(STATUS_FAILED);
            paymentRepository.save(payment);
            log.warn("Invalid payment signature: paymentId={}, orderId={}",
                    payment.getPaymentId(), payment.getOrderId());
            throw new IllegalArgumentException("Invalid Razorpay payment signature");
        }

        Payment result = markCapturedAndConfirmOrder(payment, request.getRazorpayPaymentId());
        log.info("Payment verified: paymentId={}, orderId={}, status={}",
                result.getPaymentId(), result.getOrderId(), result.getStatus());
        return result;
    }

    // ---------------------------------------------------------
    // WEBHOOK (Razorpay-initiated, at-least-once delivery)
    // ---------------------------------------------------------
    public void processWebhook(String payload, String signature, String eventId) throws Exception {

        if (!Utils.verifyWebhookSignature(payload, signature, webhookSecret)) {
            log.warn("Webhook signature invalid: eventId={}", eventId);
            throw new IllegalArgumentException("Invalid webhook signature");
        }

        // Step 1, one transaction: record the event and durably mark the money as captured
        Payment captured = transactionTemplate.execute(status -> recordEventAndMarkCaptured(payload, eventId));

        // Step 2, after commit and outside any DB transaction: tell OrderService
        if (captured != null) {
            Payment result = tryConfirmOrder(captured);
            log.info("Payment completed via webhook: paymentId={}, orderId={}, status={}",
                    result.getPaymentId(), result.getOrderId(), result.getStatus());
        }
    }

    private Payment recordEventAndMarkCaptured(String payload, String eventId) {

        if (webhookEventRepository.existsByEventId(eventId)) {
            log.info("Duplicate webhook ignored: eventId={}", eventId);
            return null;
        }

        // The unique constraint rejects a concurrent duplicate right here
        ProcessedWebhookEvent record = new ProcessedWebhookEvent();
        record.setEventId(eventId);
        record.setProcessedAt(LocalDateTime.now());
        webhookEventRepository.saveAndFlush(record);

        JSONObject event = new JSONObject(payload);
        String type = event.getString("event");

        if (!"payment.captured".equals(type)) {
            log.info("Webhook event type not handled: eventId={}, type={}", eventId, type);
            return null;
        }

        JSONObject entity = event.getJSONObject("payload")
                .getJSONObject("payment").getJSONObject("entity");
        String razorpayOrderId = entity.getString("order_id");
        String razorpayPaymentId = entity.getString("id");

        Payment payment = paymentRepository.findByRazorpayOrderId(razorpayOrderId).orElse(null);
        if (payment == null) {
            log.warn("Webhook for unknown razorpayOrderId={}, eventId={}", razorpayOrderId, eventId);
            return null; // still a 200, otherwise Razorpay keeps retrying
        }

        if (isAlreadyPaid(payment)) {
            log.info("Payment already completed, webhook is a no-op: paymentId={}", payment.getPaymentId());
            return null;
        }

        payment.setRazorpayPaymentId(razorpayPaymentId);
        payment.setStatus(STATUS_PAID_ORDER_PENDING);
        return paymentRepository.save(payment);
    }

    // ---------------------------------------------------------
    // SHARED HELPERS
    // ---------------------------------------------------------
    private boolean isAlreadyPaid(Payment payment) {
        String s = payment.getStatus();
        return STATUS_PAID.equals(s)
                || STATUS_PAID_ORDER_PENDING.equals(s)
                || STATUS_NEEDS_REVIEW.equals(s)
                || STATUS_REFUND_REQUESTED.equals(s)
                || STATUS_REFUNDED.equals(s)
                || STATUS_REFUND_FAILED.equals(s);
    }

    // Commit "money captured, order not yet confirmed" FIRST, then try the remote call
    private Payment markCapturedAndConfirmOrder(Payment payment, String razorpayPaymentId) {
        payment.setRazorpayPaymentId(razorpayPaymentId);
        payment.setStatus(STATUS_PAID_ORDER_PENDING);
        Payment saved = paymentRepository.save(payment);
        return tryConfirmOrder(saved);
    }

    private Payment tryConfirmOrder(Payment payment) {
        try {
            orderInterface.confirmOrder(payment.getOrderId());
            payment.setStatus(STATUS_PAID);
            return paymentRepository.save(payment);
        } catch (Exception e) {
            log.error("Payment captured but order confirmation failed, reconciliation will retry: "
                    + "paymentId={}, orderId={}", payment.getPaymentId(), payment.getOrderId(), e);
            return payment; // stays PAID_ORDER_CONFIRM_PENDING
        }
    }
}