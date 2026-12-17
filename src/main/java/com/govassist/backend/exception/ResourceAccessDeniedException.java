package com.govassist.backend.exception;

/**
 * Thrown when a user asks for a resource (conversation, saved scheme, ...)
 * that does not exist <em>or</em> belongs to somebody else.
 *
 * <p>Both cases deliberately produce the same exception and the same response,
 * so an attacker cannot use the API to discover which IDs exist (IDOR /
 * enumeration protection). The HTTP status is chosen in
 * {@link GlobalExceptionHandler}.
 */
public class ResourceAccessDeniedException extends RuntimeException {

    public ResourceAccessDeniedException(String message) {
        super(message);
    }
}
