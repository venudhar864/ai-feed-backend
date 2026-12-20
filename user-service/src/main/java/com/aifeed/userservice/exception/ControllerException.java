package com.aifeed.userservice.exception;

public final class ControllerException extends UserException {
    private ControllerException(Code code, String message, Throwable cause) {
        super(code, message, cause);
    }

    public static ControllerException unauthorized() {
        return new ControllerException(Code.UNAUTHORIZED, "A valid bearer token is required.", null);
    }

    public static ControllerException invalidRequest(Throwable cause) {
        return new ControllerException(Code.INVALID_REQUEST, "Invalid user data or parameters.", cause);
    }
}
