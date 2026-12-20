package com.aifeed.postservice.exception;

public final class ServiceException extends PostException {
    private ServiceException(Code code, String message) {
        super(code, message);
    }

    public ServiceException(DaoException cause) {
        super(Code.DATABASE_ERROR, cause.getMessage(), cause);
    }

    public static ServiceException invalidPagination() {
        return new ServiceException(Code.INVALID_REQUEST,
                "Limit must be 1 to 100 and offset must be non-negative.");
    }

    public static ServiceException postNotFound() {
        return new ServiceException(Code.POST_NOT_FOUND, "Post not found.");
    }
}
