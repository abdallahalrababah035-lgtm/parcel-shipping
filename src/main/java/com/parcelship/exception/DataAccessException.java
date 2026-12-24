package com.parcelship.exception;

/** The database could not complete an operation. */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
