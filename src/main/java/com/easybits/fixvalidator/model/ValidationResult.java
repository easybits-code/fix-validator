package com.easybits.fixvalidator.model;

import lombok.Builder;
import lombok.Value;

import java.util.Collections;
import java.util.List;

@Value
@Builder
public class ValidationResult {
    boolean valid;
    FixOrderData orderData;
    @Builder.Default
    List<String> errors = Collections.emptyList();

    public static ValidationResult success(FixOrderData orderData) {
        return ValidationResult.builder()
                .valid(true)
                .orderData(orderData)
                .errors(Collections.emptyList())
                .build();
    }

    public static ValidationResult failure(List<String> errors) {
        return ValidationResult.builder()
                .valid(false)
                .orderData(null)
                .errors(List.copyOf(errors))
                .build();
    }
}
