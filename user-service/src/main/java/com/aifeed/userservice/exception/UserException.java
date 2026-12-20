package com.aifeed.userservice.exception;

public abstract class UserException extends RuntimeException {
    public enum Code {
        INVALID_REQUEST, UNAUTHORIZED, USER_NOT_FOUND, USER_CONFLICT, DATABASE_ERROR
    }

    private final Code code;

    protected UserException(Code code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public Code code() {
        return code;
    }
}
