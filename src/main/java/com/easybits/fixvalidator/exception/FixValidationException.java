package com.easybits.fixvalidator.exception;

import lombok.Getter;

import java.util.List;

@Getter
public class FixValidationException extends RuntimeException {
    private final List<String> validationErrors;

    public FixValidationException(String message, List<String> validationErrors) {
        super(message);
        this.validationErrors = List.copyOf(validationErrors);
    }
}
