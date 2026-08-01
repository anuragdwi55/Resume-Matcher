package com.jobmatch.exception;

import org.springframework.http.HttpStatus;

/**
 * Base API exception with an HTTP status for GlobalExceptionHandler.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
