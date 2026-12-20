package com.aifeed.postservice.exception;

public final class DaoException extends PostException {
    public DaoException(Throwable cause) {
        super(Code.DATABASE_ERROR, "Unable to complete the post database operation.", cause);
    }
}
