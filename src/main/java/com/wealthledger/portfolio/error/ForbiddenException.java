package com.wealthledger.portfolio.error;

/** Authenticated but not allowed to touch this resource. Maps to HTTP 403. */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
