package com.jobtracker.exception;

/**
 * Thrown when a requested record does not exist. The {@link GlobalExceptionHandler}
 * turns this into an HTTP 404 response.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
