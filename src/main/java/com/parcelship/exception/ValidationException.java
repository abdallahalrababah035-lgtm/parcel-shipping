package com.parcelship.exception;

/** An entered value is missing or outside its limits. */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
