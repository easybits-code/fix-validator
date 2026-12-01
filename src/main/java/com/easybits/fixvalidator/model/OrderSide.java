package com.easybits.fixvalidator.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Optional;

@Getter
@RequiredArgsConstructor
public enum OrderSide {
    BUY("1", "Buy"),
    SELL("2", "Sell"),
    BUY_MINUS("3", "Buy Minus"),
    SELL_PLUS("4", "Sell Plus"),
    SELL_SHORT("5", "Sell Short"),
    SELL_SHORT_EXEMPT("6", "Sell Short Exempt");

    private final String fixCode;
    private final String description;

    public static Optional<OrderSide> fromFixCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(side -> side.fixCode.equals(code.trim()))
                .findFirst();
    }
}
