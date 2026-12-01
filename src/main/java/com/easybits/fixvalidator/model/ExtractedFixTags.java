package com.easybits.fixvalidator.model;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;

@Value
@Builder
public class ExtractedFixTags {
    String account;
    String ticker;
    String side;
    BigDecimal quantity;
    BigDecimal price;
}
