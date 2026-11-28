package com.gymflow.service;

/** A rule violation that should be shown to the user as a friendly message. */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
