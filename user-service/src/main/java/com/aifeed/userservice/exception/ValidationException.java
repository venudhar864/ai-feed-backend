package com.aifeed.userservice.exception;

public final class ValidationException extends UserException {
    public ValidationException(String message) {
        super(Code.INVALID_REQUEST, message, null);
    }
}
