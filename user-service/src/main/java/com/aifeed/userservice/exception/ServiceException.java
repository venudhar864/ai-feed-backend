package com.aifeed.userservice.exception;

public final class ServiceException extends UserException {
    public ServiceException(DaoException cause) {
        super(cause.code(), cause.getMessage(), cause);
    }

    private ServiceException(Code code, String message) {
        super(code, message, null);
    }

    public static ServiceException notFound() {
        return new ServiceException(Code.USER_NOT_FOUND, "User not found.");
    }

    public static ServiceException invalidPage() {
        return new ServiceException(Code.INVALID_REQUEST, "Limit must be 1 to 100 and offset must be non-negative.");
    }
}
