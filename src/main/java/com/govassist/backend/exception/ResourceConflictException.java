package com.govassist.backend.exception;

/** Thrown when a request conflicts with existing data (HTTP 409), e.g. a duplicate e-mail. */
public class ResourceConflictException extends RuntimeException {

    public ResourceConflictException(String message) {
        super(message);
    }
}
