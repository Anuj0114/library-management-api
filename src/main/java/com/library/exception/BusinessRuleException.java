package com.library.exception;

/** Thrown when a library rule is broken, e.g. no copies left. Becomes HTTP 409 or 400. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
