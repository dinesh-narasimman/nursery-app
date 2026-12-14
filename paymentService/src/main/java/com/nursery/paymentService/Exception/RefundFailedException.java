package com.nursery.paymentService.Exception;

public class RefundFailedException extends RuntimeException {
    public RefundFailedException(String message) { super(message); }
}