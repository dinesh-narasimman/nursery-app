package com.nursery.paymentService.Service;

import com.nursery.paymentService.Dao.PaymentRepository;
import com.nursery.paymentService.Feign.OrderInterface;
import com.nursery.paymentService.Modal.Payment;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class PaymentReconciliationService {

    private final PaymentRepository paymentRepository;
    private final OrderInterface orderInterface;



    @Value("${payment.reconcile.max-attempts:10}")
    private int maxAttempts;

    public PaymentReconciliationService(PaymentRepository paymentRepository,
                                        OrderInterface orderInterface) {
        this.paymentRepository = paymentRepository;
        this.orderInterface = orderInterface;
    }

    @Scheduled(fixedDelayString = "${payment.reconcile.interval-ms:60000}",
            initialDelayString = "${payment.reconcile.initial-delay-ms:30000}")
    public void reconcilePendingPayments() {
        List<Payment> pending = paymentRepository.findByStatus(PaymentService.STATUS_PAID_ORDER_PENDING);
        if (pending.isEmpty()) {
            return;
        }
        log.info("Reconciliation run: {} payment(s) awaiting order confirmation", pending.size());

        for (Payment payment : pending) {
            try {
                reconcileOne(payment);
            } catch (Exception e) {
                log.error("Reconciliation failed unexpectedly: paymentId={}", payment.getPaymentId(), e);
            }
        }
    }

    private void reconcileOne(Payment payment) {
        int attempts = (payment.getReconcileAttempts() == null ? 0 : payment.getReconcileAttempts()) + 1;
        payment.setReconcileAttempts(attempts);
        payment.setLastReconcileAt(LocalDateTime.now());

        try {
            orderInterface.confirmOrder(payment.getOrderId());
            payment.setStatus(PaymentService.STATUS_PAID);
            payment.setReconcileNote(null);
            log.info("Reconciled: paymentId={}, orderId={}, attempts={}",
                    payment.getPaymentId(), payment.getOrderId(), attempts);

        } catch (FeignException e) {
            if (isPermanent(e)) {
                markForReview(payment, "OrderService rejected confirm with status " + e.status());
            } else if (attempts >= maxAttempts) {
                markForReview(payment, "Gave up after " + attempts + " attempts, last status " + e.status());
            } else {
                log.warn("Reconcile attempt {} failed (retryable): paymentId={}, orderId={}, status={}",
                        attempts, payment.getPaymentId(), payment.getOrderId(), e.status());
            }

        } catch (Exception e) {
            if (attempts >= maxAttempts) {
                markForReview(payment, "Gave up after " + attempts + " attempts: " + e.getClass().getSimpleName());
            } else {
                log.warn("Reconcile attempt {} failed: paymentId={}, orderId={}",
                        attempts, payment.getPaymentId(), payment.getOrderId(), e);
            }
        }

        paymentRepository.save(payment);
    }

    // 4xx means retrying will never help, except 408 (timeout) and 429 (rate limit)
    private boolean isPermanent(FeignException e) {
        int s = e.status();
        return s >= 400 && s < 500 && s != 408 && s != 429;
    }

    private void markForReview(Payment payment, String note) {
        payment.setStatus(PaymentService.STATUS_NEEDS_REVIEW);
        payment.setReconcileNote(note);
        log.error("Payment needs manual review: paymentId={}, orderId={}, reason={}",
                payment.getPaymentId(), payment.getOrderId(), note);
    }
}