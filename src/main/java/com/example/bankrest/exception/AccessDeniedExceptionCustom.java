package com.example.bankrest.exception;

public class AccessDeniedExceptionCustom extends RuntimeException {
    public AccessDeniedExceptionCustom(String message) {
        super(message);
    }
}
