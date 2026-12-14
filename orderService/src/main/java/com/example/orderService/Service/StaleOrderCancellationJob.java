package com.example.orderService.Service;

import com.example.orderService.Dao.OrderRepo;
import com.example.orderService.Modal.Order;
import com.example.orderService.Modal.Status;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class StaleOrderCancellationJob {

    private final OrderRepo orderRepo;
    private final OrderService orderService;

    @Value("${order.stale-pending.minutes:30}")
    private long staleMinutes;

    public StaleOrderCancellationJob(OrderRepo orderRepo, OrderService orderService) {
        this.orderRepo = orderRepo;
        this.orderService = orderService;
    }

    @Scheduled(fixedDelayString = "${order.stale-pending.interval-ms:60000}",
            initialDelayString = "${order.stale-pending.initial-delay-ms:30000}")
    public void cancelStaleOrders() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(staleMinutes);
        List<Order> stale = orderRepo.findByStatusAndOrderDateBefore(Status.PAYMENT_PENDING, cutoff);
        if (stale.isEmpty()) {
            return;
        }
        log.info("Stale order run: {} unpaid order(s) older than {} minutes", stale.size(), staleMinutes);

        for (Order order : stale) {
            try {
                orderService.cancelOrder(order.getOrderId());
            } catch (Exception e) {
                log.error("Could not cancel stale order: orderId={}", order.getOrderId(), e);
            }
        }
    }
}