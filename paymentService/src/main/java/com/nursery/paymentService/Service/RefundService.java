package com.nursery.paymentService.Service;

import com.nursery.paymentService.Dao.PaymentRefundRepository;
import com.nursery.paymentService.Dao.PaymentRepository;
import com.nursery.paymentService.Exception.InvalidPaymentStateException;
import com.nursery.paymentService.Exception.RefundFailedException;
import com.nursery.paymentService.Feign.OrderInterface;
import com.nursery.paymentService.Modal.Payment;
import com.nursery.paymentService.Modal.PaymentRefund;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
public class RefundService {

    private static final String REQUESTED = "REQUESTED";
    private static final String ISSUED = "ISSUED";
    private static final String FAILED = "FAILED";

    private final RazorpayClient razorpayClient;
    private final PaymentRepository paymentRepository;
    private final PaymentRefundRepository refundRepository;
    private OrderInterface orderInterface;

    public RefundService(RazorpayClient razorpayClient,
                         PaymentRepository paymentRepository,
                         PaymentRefundRepository refundRepository, OrderInterface orderInterface) {
        this.razorpayClient = razorpayClient;
        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
        this.orderInterface = orderInterface;
    }

    public Payment refundPayment(Long paymentId, String reason) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment record not found"));

        // Idempotent: a second call on a refunded payment changes nothing
        if (PaymentService.STATUS_REFUNDED.equals(payment.getStatus())) {
            log.info("Refund already issued, nothing to do: paymentId={}", paymentId);
            return payment;
        }

        boolean refundable = PaymentService.STATUS_NEEDS_REVIEW.equals(payment.getStatus())
                || PaymentService.STATUS_REFUND_FAILED.equals(payment.getStatus())
                || PaymentService.STATUS_REFUND_REQUESTED.equals(payment.getStatus());
        if (!refundable) {
            throw new InvalidPaymentStateException("Payment " + paymentId + " is "
                    + payment.getStatus() + ", only NEEDS_REVIEW payments can be refunded");
        }

        // Step 1: record the intent BEFORE touching Razorpay
        PaymentRefund refund = findOrCreateRefundRecord(payment, reason);
        payment.setStatus(PaymentService.STATUS_REFUND_REQUESTED);
        paymentRepository.save(payment);

        // Step 2: ask Razorpay first, in case an earlier attempt succeeded but we crashed before saving
        try {
            String refundId;
            var existing = razorpayClient.payments.fetchAllRefunds(
                    payment.getRazorpayPaymentId(), new JSONObject());

            if (!existing.isEmpty()) {
                refundId = existing.get(0).get("id");
                log.info("Adopting existing Razorpay refund: paymentId={}, refundId={}", paymentId, refundId);
            } else {
                JSONObject request = new JSONObject();   // no amount means a full refund
                request.put("receipt", "refund_pay_" + paymentId);
                JSONObject notes = new JSONObject();
                notes.put("reason", reason);
                request.put("notes", notes);

                var created = razorpayClient.payments.refund(payment.getRazorpayPaymentId(), request);
                refundId = created.get("id");
            }

            // Step 3: record the outcome
            refund.setRazorpayRefundId(refundId);
            refund.setStatus(ISSUED);
            refund.setNote(null);
            refundRepository.save(refund);

            payment.setStatus(PaymentService.STATUS_REFUNDED);
            Payment saved = paymentRepository.save(payment);
            try {
                orderInterface.cancelOrder(payment.getOrderId());
            } catch (Exception e) {
                log.warn("Refund issued but order cancellation failed, cancel the order manually: orderId={}",
                        payment.getOrderId(), e);
            }
            log.info("Refund issued: paymentId={}, orderId={}, refundId={}",
                    paymentId, payment.getOrderId(), refundId);
            return saved;

        } catch (Exception e) {
            refund.setStatus(FAILED);
            refund.setNote(e.getMessage());
            refundRepository.save(refund);

            payment.setStatus(PaymentService.STATUS_REFUND_FAILED);
            paymentRepository.save(payment);
            log.error("Refund failed: paymentId={}, orderId={}", paymentId, payment.getOrderId(), e);
            throw new RefundFailedException("Razorpay refund failed: " + e.getMessage());
        }
    }

    private PaymentRefund findOrCreateRefundRecord(Payment payment, String reason) {
        return refundRepository.findByPaymentId(payment.getPaymentId()).orElseGet(() -> {
            PaymentRefund r = new PaymentRefund();
            r.setPaymentId(payment.getPaymentId());
            r.setRazorpayPaymentId(payment.getRazorpayPaymentId());
            r.setAmount(payment.getAmount());
            r.setStatus(REQUESTED);
            r.setReason(reason);
            r.setCreatedAt(LocalDateTime.now());
            try {
                return refundRepository.save(r);
            } catch (DataIntegrityViolationException e) {
                // a concurrent call created it first
                return refundRepository.findByPaymentId(payment.getPaymentId()).orElseThrow(() -> e);
            }
        });
    }
}