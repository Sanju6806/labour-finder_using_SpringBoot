package com.labourfinder.labour.exception;

/** Raised when a downstream microservice cannot be reached. Mapped to HTTP 503. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }
}
