package com.fstevanovic.transfermarket.transfer.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** A failure with a message that is safe to show to the caller and the HTTP status it maps to. */
@Getter
public class ServiceException extends RuntimeException {

    private final HttpStatus status;

    public ServiceException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public static ServiceException notFound(String message) {
        return new ServiceException(HttpStatus.NOT_FOUND, message);
    }

    public static ServiceException badRequest(String message) {
        return new ServiceException(HttpStatus.BAD_REQUEST, message);
    }

    public static ServiceException conflict(String message) {
        return new ServiceException(HttpStatus.CONFLICT, message);
    }

    /** A service this one depends on failed or could not be reached. */
    public static ServiceException dependencyUnavailable(String message) {
        return new ServiceException(HttpStatus.BAD_GATEWAY, message);
    }
}
