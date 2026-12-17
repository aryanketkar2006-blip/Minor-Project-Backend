package com.govassist.backend.exception;

/**
 * Thrown when a JWT is cryptographically valid but lacks the claims this
 * application needs (for example a {@code sub} that is not a UUID).
 */
public class InvalidTokenClaimsException extends RuntimeException {

    public InvalidTokenClaimsException(String message) {
        super(message);
    }
}
