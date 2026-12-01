package com.easybits.fixvalidator.model;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;

@Value
@Builder
public class FixOrderData {
    String account;
    OrderSide side;
    String ticker;
    BigDecimal quantity;
    BigDecimal price;
}
