package com.aifeed.userservice.controller;

import com.aifeed.userservice.exception.ControllerException;
import com.aifeed.userservice.exception.DaoException;
import com.aifeed.userservice.exception.UserException;
import com.aifeed.userservice.exception.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(assignableTypes = UserController.class)
public class UserExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(UserExceptionHandler.class);

    public record ErrorBody(int status, UserException.Code code, String message) {}

    @ExceptionHandler(UserException.class)
    ResponseEntity<ErrorBody> handle(UserException ex) {
        HttpStatus status = switch (ex.code()) {
            case INVALID_REQUEST -> HttpStatus.BAD_REQUEST;
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case USER_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case USER_CONFLICT -> HttpStatus.CONFLICT;
            case DATABASE_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        if (status.is5xxServerError()) {
            log.error("User persistence failed", ex);
        }
        var response = ResponseEntity.status(status);
        if (status == HttpStatus.UNAUTHORIZED) {
            response.header("WWW-Authenticate", "Bearer");
        }
        return response.body(new ErrorBody(status.value(), ex.code(), ex.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorBody> invalidBody(HttpMessageNotReadableException ex) {
        // Jackson wraps validation failures from the record constructor.
        for (Throwable cause = ex.getCause(); cause != null; cause = cause.getCause()) {
            if (cause instanceof ValidationException validation) {
                return handle(validation);
            }
        }
        return handle(ControllerException.invalidRequest(ex));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ErrorBody> invalidParameter(MethodArgumentTypeMismatchException ex) {
        return handle(ControllerException.invalidRequest(ex));
    }

    // Transaction startup and commit can fail outside the DAO.
    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    ResponseEntity<ErrorBody> database(RuntimeException ex) {
        return handle(new DaoException(ex));
    }
}
