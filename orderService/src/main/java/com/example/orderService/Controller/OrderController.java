package com.example.orderService.Controller;

import com.example.orderService.Modal.*;
import com.example.orderService.Service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.weaver.ast.Or;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
@Slf4j
@RestController
@RequestMapping("order")
public class OrderController {

    @Autowired
    OrderService orderService;

    @PostMapping("createOrder")
    public ResponseEntity<Response> createOrder(@RequestHeader("X-USER-ID") Long userId, @RequestBody OrderDto orderDto)
    {
        log.info("Creating order for user: {}", userId);
        return new ResponseEntity<>(orderService.createOrder(userId,orderDto), HttpStatus.CREATED);
    }

    @GetMapping("getOrder/{id}")
    public ResponseEntity<OrderDto> getOrder(@PathVariable Long id)
    {
        return new ResponseEntity<>(orderService.getOrder(id),HttpStatus.OK);
    }

    @GetMapping("getOrders")
    public ResponseEntity<List<OrderDto>> getOrders()
    {
        return new ResponseEntity<>(orderService.getOrders(),HttpStatus.OK);
    }

    @GetMapping("getOrderByUserId")
    public ResponseEntity<List<OrderDto>> getOrderByUserId( @RequestHeader("X-USER-ID") Long userId)
    {
        return new ResponseEntity<>(orderService.getOrderByUserId(userId),HttpStatus.OK);
    }

//    @PutMapping("/{orderId}/status")
//    public ResponseEntity<OrderDto> updateOrderStatus(@PathVariable Long orderId, @RequestBody StatusUpdateDto status )
//    {
//        return new ResponseEntity<>(orderService.updateStatus(orderId,status),HttpStatus.OK);
//    }
    @PutMapping("/confirm/{orderId}")
    public ResponseEntity<?> confirmOrder(
            @PathVariable Long orderId) {

        return ResponseEntity.ok(
                orderService.updateStatus(orderId)
        );
    }
    @PutMapping("/cancel/{orderId}")
    public ResponseEntity<OrderDto> cancelOrder(@PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.cancelOrder(orderId));
    }

    @GetMapping("/internal/summary/{orderId}")
    public ResponseEntity<OrderSummaryDto> getOrderSummary(@PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.getOrderSummary(orderId));
    }
}
