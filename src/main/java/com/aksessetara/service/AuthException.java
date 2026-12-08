package com.aksessetara.service;

/**
 * Domain exception raised when registration or login validation/authentication fails.
 */
public class AuthException extends RuntimeException {

    public AuthException(String message) {
        super(message);
    }
}
