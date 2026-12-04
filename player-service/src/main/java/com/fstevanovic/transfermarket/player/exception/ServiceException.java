package com.fstevanovic.transfermarket.player.exception;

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
}
