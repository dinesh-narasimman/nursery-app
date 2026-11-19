package com.example.cartService.Exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(CartNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleCartNotFound(
            CartNotFoundException ex, HttpServletRequest request) {

        log.warn("Cart not found at {} - {}", request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.NOT_FOUND, "CART_NOT_FOUND", ex.getMessage(), request);
    }

    @ExceptionHandler(EmptyCartException.class)
    public ResponseEntity<ErrorResponse> handleEmptyCart(
            EmptyCartException ex, HttpServletRequest request) {

        log.warn("Empty cart at {} - {}", request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.BAD_REQUEST, "CART_EMPTY", ex.getMessage(), request);
    }

    @ExceptionHandler(ProductServiceUnavailableException.class)
    public ResponseEntity<ErrorResponse> handleProductUnavailable(
            ProductServiceUnavailableException ex, HttpServletRequest request) {

        log.error("ProductService unavailable at {}", request.getRequestURI());
        return build(HttpStatus.SERVICE_UNAVAILABLE, "PRODUCT_SERVICE_UNAVAILABLE", ex.getMessage(), request);
    }

    @ExceptionHandler(OrderServiceUnavailableException.class)
    public ResponseEntity<ErrorResponse> handleOrderUnavailable(
            OrderServiceUnavailableException ex, HttpServletRequest request) {

        log.error("OrderService unavailable at {}", request.getRequestURI());
        return build(HttpStatus.SERVICE_UNAVAILABLE, "ORDER_SERVICE_UNAVAILABLE", ex.getMessage(), request);
    }

    @ExceptionHandler(feign.RetryableException.class)
    public ResponseEntity<ErrorResponse> handleFeignTimeout(
            feign.RetryableException ex, HttpServletRequest request) {

        log.error("Downstream call failed (timeout/connection issue) at {}", request.getRequestURI(), ex);
        return build(HttpStatus.SERVICE_UNAVAILABLE, "DOWNSTREAM_TIMEOUT",
                "A required service did not respond in time.", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex, HttpServletRequest request) {

        log.error("Unexpected error at {}", request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR",
                "An unexpected error occurred. Please try again later.", request);
    }

    private ResponseEntity<ErrorResponse> build(
            HttpStatus status, String errorCode, String message, HttpServletRequest request) {

        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(), status.value(), errorCode, message, request.getRequestURI());
        return ResponseEntity.status(status).body(response);
    }
}