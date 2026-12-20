package com.aifeed.postservice.exception;

public class PostException extends RuntimeException {
    public enum Code {
        INVALID_REQUEST, UNAUTHORIZED, POST_NOT_FOUND, DATABASE_ERROR
    }

    private final Code code;

    public PostException(Code code, String message) {
        this(code, message, null);
    }

    protected PostException(Code code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public Code code() {
        return code;
    }
}
