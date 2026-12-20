package com.aifeed.userservice.exception;

public final class DaoException extends UserException {
    public DaoException(Throwable cause) {
        super(Code.DATABASE_ERROR, "Unable to complete the user database operation.", cause);
    }

    private DaoException(Code code, String message, Throwable cause) {
        super(code, message, cause);
    }

    public static DaoException conflict(Throwable cause) {
        return new DaoException(Code.USER_CONFLICT, "Account, username or email already registered.", cause);
    }
}
