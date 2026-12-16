package com.wealthledger.portfolio.error;

/** A uniqueness or state conflict (e.g. duplicate email, settling a non-pending trade). Maps to HTTP 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
