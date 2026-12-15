package com.example.floodmonitor.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class of all expected API errors. Each subclass maps to one HTTP status code;
 * the message is shown to the client (German, user-facing).
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    /** 400 – invalid input (parameters or body). */
    public static class BadRequestException extends ApiException {
        public BadRequestException(String message) { super(HttpStatus.BAD_REQUEST, message); }
    }

    /** 401 – authentication (API key) missing. */
    public static class UnauthorizedException extends ApiException {
        public UnauthorizedException(String message) { super(HttpStatus.UNAUTHORIZED, message); }
    }

    /** 403 – authenticated, but not allowed. */
    public static class ForbiddenException extends ApiException {
        public ForbiddenException(String message) { super(HttpStatus.FORBIDDEN, message); }
    }

    /** 404 – resource does not exist. */
    public static class NotFoundException extends ApiException {
        public NotFoundException(String message) { super(HttpStatus.NOT_FOUND, message); }
    }

    /** 409 – conflict with the current state (e.g. id already used). */
    public static class ConflictException extends ApiException {
        public ConflictException(String message) { super(HttpStatus.CONFLICT, message); }
    }
}
