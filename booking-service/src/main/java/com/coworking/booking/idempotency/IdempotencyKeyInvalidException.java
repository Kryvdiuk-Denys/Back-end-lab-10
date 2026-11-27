package com.coworking.booking.idempotency;

public class IdempotencyKeyInvalidException extends IllegalArgumentException {

    public IdempotencyKeyInvalidException(String message) {
        super(message);
    }
}
