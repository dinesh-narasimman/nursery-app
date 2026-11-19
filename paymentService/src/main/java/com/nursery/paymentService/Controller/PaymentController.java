package com.nursery.paymentService.Controller;

import com.nursery.paymentService.Dto.PaymentRequest;
import com.nursery.paymentService.Dto.VerifyPaymentRequest;
import com.nursery.paymentService.Modal.Payment;
import com.nursery.paymentService.Service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/payment")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/create")
    public ResponseEntity<Payment> createPayment(@RequestBody PaymentRequest request) throws Exception {
        Payment payment = paymentService.createPayment(
                request.getUserId(), request.getOrderId(), request.getAmount());
        return ResponseEntity.ok(payment);
    }

    @PostMapping("/verify")
    public ResponseEntity<Payment> verifyPayment(@RequestBody VerifyPaymentRequest request) throws Exception {
        Payment payment = paymentService.verifyPayment(request);
        return ResponseEntity.ok(payment);
    }
}