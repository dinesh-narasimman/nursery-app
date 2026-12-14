package com.nursery.paymentService.Controller;

import com.nursery.paymentService.Dto.PaymentRequest;
import com.nursery.paymentService.Dto.VerifyPaymentRequest;
import com.nursery.paymentService.Modal.Payment;
import com.nursery.paymentService.Service.PaymentService;
import com.nursery.paymentService.Service.RefundService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/payment")
public class PaymentController {

    private final PaymentService paymentService;
    private final RefundService refundService;

    public PaymentController(PaymentService paymentService, RefundService refundService) {
        this.paymentService = paymentService;
        this.refundService=refundService;
    }

    @PostMapping("/create")
    public ResponseEntity<Payment> createPayment(
            @RequestHeader("X-USER-ID") Long userId,
            @RequestBody PaymentRequest request) throws Exception {
        return ResponseEntity.ok(paymentService.createPayment(userId, request.getOrderId()));
    }

    @PostMapping("/verify")
    public ResponseEntity<Payment> verifyPayment(@RequestBody VerifyPaymentRequest request) throws Exception {
        return ResponseEntity.ok(paymentService.verifyPayment(request));
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> webhook(
            @RequestBody String payload,
            @RequestHeader("X-Razorpay-Signature") String signature,
            @RequestHeader("X-Razorpay-Event-Id") String eventId) throws Exception {

        try {
            paymentService.processWebhook(payload, signature, eventId);
        } catch (DataIntegrityViolationException e) {
            log.info("Concurrent duplicate webhook ignored: eventId={}", eventId);
        }
        return ResponseEntity.ok("OK");
    }
    @PostMapping("/refund/{paymentId}")
    public ResponseEntity<Payment> refund(
            @PathVariable Long paymentId,
            @RequestParam(defaultValue = "Order could not be confirmed") String reason) {
        return ResponseEntity.ok(refundService.refundPayment(paymentId, reason));
    }
}