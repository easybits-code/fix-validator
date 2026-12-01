package com.easybits.fixvalidator.cucumber;

import com.easybits.fixvalidator.model.FixOrderData;
import com.easybits.fixvalidator.model.OrderSide;
import com.easybits.fixvalidator.util.FixChecksumUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Random;

public class RandomFixMessageGenerator {

    private static final List<String> SAMPLE_TICKERS = List.of(
            "AAPL", "MSFT", "GOOGL", "AMZN", "NVDA", "TSLA", "META",
            "PETR4", "VALE3", "ITUB4", "BBDC4", "WEGE3", "B3SA3", "ABEV3"
    );

    private static final List<String> BEGIN_STRINGS = List.of("FIX.4.2", "FIX.4.4", "FIXT.1.1");

    private final Random random;

    public RandomFixMessageGenerator(long seed) {
        this.random = new Random(seed);
    }

    public GeneratedFixCase generateValidCase(int index) {
        String beginString = BEGIN_STRINGS.get(random.nextInt(BEGIN_STRINGS.size()));
        String account = String.format("ACC-%04d-%d", 1000 + random.nextInt(9000), index);
        OrderSide side = OrderSide.values()[random.nextInt(OrderSide.values().length)];
        String ticker = SAMPLE_TICKERS.get(random.nextInt(SAMPLE_TICKERS.size()));
        BigDecimal quantity = BigDecimal.valueOf(1 + random.nextInt(100_000));
        BigDecimal price = BigDecimal.valueOf(1.0 + (random.nextDouble() * 999.0))
                .setScale(2, RoundingMode.HALF_UP);

        String body = "35=D" + FixChecksumUtil.SOH +
                "1=" + account + FixChecksumUtil.SOH +
                "11=CLORD-" + index + "-" + random.nextInt(100000) + FixChecksumUtil.SOH +
                "54=" + side.getFixCode() + FixChecksumUtil.SOH +
                "55=" + ticker + FixChecksumUtil.SOH +
                "38=" + quantity.toPlainString() + FixChecksumUtil.SOH +
                "40=2" + FixChecksumUtil.SOH +
                "44=" + price.toPlainString() + FixChecksumUtil.SOH;

        String headerAndBody = "8=" + beginString + FixChecksumUtil.SOH +
                "9=" + body.length() + FixChecksumUtil.SOH +
                body;

        String checksum = FixChecksumUtil.calculateChecksum(headerAndBody);
        String fullSohMessage = headerAndBody + "10=" + checksum + FixChecksumUtil.SOH;

        // Alternate between SOH () and pipe '|' delimiters across cases
        String rawMessage = (index % 2 == 0)
                ? fullSohMessage
                : fullSohMessage.replace(FixChecksumUtil.SOH, '|');

        FixOrderData expected = FixOrderData.builder()
                .account(account)
                .side(side)
                .ticker(ticker)
                .quantity(quantity)
                .price(price)
                .build();

        return new GeneratedFixCase(rawMessage, expected, true, null);
    }

    public GeneratedFixCase generateInvalidCase(int index) {
        int mutationType = index % 7;
        GeneratedFixCase base = generateValidCase(index);
        String raw = base.rawMessage();

        return switch (mutationType) {
            case 0 -> new GeneratedFixCase(
                    raw.replaceFirst("1=[^\u0001|]+", "1="),
                    null, false, "Missing required tag 1 (Account)"
            );
            case 1 -> new GeneratedFixCase(
                    raw.replaceFirst("54=[^\u0001|]+", "54=99"),
                    null, false, "Invalid value for tag 54 (Side)"
            );
            case 2 -> new GeneratedFixCase(
                    raw.replaceFirst("55=[^\u0001|]+", ""),
                    null, false, "Missing required tag 55 (Symbol/Ticker)"
            );
            case 3 -> new GeneratedFixCase(
                    raw.replaceFirst("38=[^\u0001|]+", "38=-50"),
                    null, false, "Tag 38 (OrderQty/Quantity) must be greater than zero"
            );
            case 4 -> new GeneratedFixCase(
                    raw.replaceFirst("44=[^\u0001|]+", "44=0.00"),
                    null, false, "Tag 44 (Price) must be greater than zero"
            );
            case 5 -> new GeneratedFixCase(
                    raw.replaceFirst("44=[^\u0001|]+", "44=INVALID_PRICE"),
                    null, false, "Invalid numeric value for tag 44 (Price)"
            );
            default -> new GeneratedFixCase(
                    raw.replaceFirst("10=\\d{3}", "10=999"),
                    null, false, "Invalid CheckSum (tag 10)"
            );
        };
    }

    public record GeneratedFixCase(
            String rawMessage,
            FixOrderData expectedOrder,
            boolean shouldBeValid,
            String expectedErrorSubstring
    ) {}
}
