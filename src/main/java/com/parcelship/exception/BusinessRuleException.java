package com.parcelship.exception;

/** The data is valid, but a rule does not allow the action now. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
