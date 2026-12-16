package com.wealthledger.portfolio.error;

/**
 * A domain rule was violated (e.g. insufficient cash for a BUY, position too small for a SELL).
 * Maps to HTTP 422 Unprocessable Entity.
 */
public class BusinessRuleException extends RuntimeException {

    private final String code;

    public BusinessRuleException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
