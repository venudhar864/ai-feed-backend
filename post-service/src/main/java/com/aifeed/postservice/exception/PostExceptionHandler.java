package com.aifeed.postservice.exception;

import com.aifeed.postservice.controller.PostController;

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

@RestControllerAdvice(assignableTypes = PostController.class)
public class PostExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(PostExceptionHandler.class);

    public record ErrorBody(int status, PostException.Code code, String message) {}

    @ExceptionHandler({ServiceException.class, DaoException.class, PostException.class})
    public ResponseEntity<ErrorBody> handle(PostException ex) {
        HttpStatus status = switch (ex.code()) {
            case INVALID_REQUEST -> HttpStatus.BAD_REQUEST;
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case POST_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case DATABASE_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        if (status.is5xxServerError()) {
            log.error("Post persistence failed", ex);
        }
        var response = ResponseEntity.status(status);
        if (status == HttpStatus.UNAUTHORIZED) {
            response.header("WWW-Authenticate", "Bearer");
        }
        return response.body(new ErrorBody(status.value(), ex.code(), ex.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorBody> invalidBody(HttpMessageNotReadableException ex) {
        // Jackson wraps validation failures raised by the record constructor.
        for (Throwable cause = ex.getCause(); cause != null; cause = cause.getCause()) {
            if (cause instanceof PostException validation) {
                return handle(validation);
            }
        }
        return handle(new PostException(PostException.Code.INVALID_REQUEST, "Invalid post request body."));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorBody> invalidParameter(MethodArgumentTypeMismatchException ex) {
        return handle(new PostException(PostException.Code.INVALID_REQUEST, "Invalid parameter: " + ex.getName()));
    }

    // Transaction startup and commit can fail outside the DAO.
    @ExceptionHandler({TransactionException.class, DataAccessException.class})
    public ResponseEntity<ErrorBody> transactionFailure(RuntimeException ex) {
        return handle(new DaoException(ex));
    }
}
