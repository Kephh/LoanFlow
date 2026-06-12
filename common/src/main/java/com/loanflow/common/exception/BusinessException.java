package com.loanflow.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base exception for business rule violations.
 * Services throw this and their GlobalExceptionHandler converts it to ApiErrorResponse.
 */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public BusinessException(String message) {
        this(message, HttpStatus.BAD_REQUEST);
    }

    public HttpStatus getStatus() {
        return status;
    }
}
