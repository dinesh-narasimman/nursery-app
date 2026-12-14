package com.nursery.paymentService.Exception;

public class InvalidPaymentStateException extends RuntimeException {
    public InvalidPaymentStateException(String message) { super(message); }
}