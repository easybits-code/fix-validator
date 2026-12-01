package com.easybits.fixvalidator.validator;

import com.easybits.fixvalidator.exception.FixValidationException;
import com.easybits.fixvalidator.model.FixOrderData;
import com.easybits.fixvalidator.model.OrderSide;
import com.easybits.fixvalidator.model.ValidationResult;
import com.easybits.fixvalidator.parser.FixMessageParser;
import com.easybits.fixvalidator.parser.FixMessageParser.ParsedFixMessage;
import com.easybits.fixvalidator.util.FixChecksumUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

@Slf4j
@RequiredArgsConstructor
public class FixMessageValidator {

    public static final int TAG_BEGIN_STRING = 8;
    public static final int TAG_BODY_LENGTH = 9;
    public static final int TAG_MSG_TYPE = 35;
    public static final int TAG_ACCOUNT = 1;
    public static final int TAG_SIDE = 54;
    public static final int TAG_SYMBOL = 55;
    public static final int TAG_ORDER_QTY = 38;
    public static final int TAG_PRICE = 44;
    public static final int TAG_CHECKSUM = 10;

    private static final Set<String> SUPPORTED_BEGIN_STRINGS = Set.of(
            "FIX.4.0", "FIX.4.1", "FIX.4.2", "FIX.4.3", "FIX.4.4", "FIX.5.0", "FIXT.1.1"
    );
    private static final Pattern ACCOUNT_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,32}$");
    private static final Pattern TICKER_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{1,16}$");

    private final FixMessageParser parser;

    public FixMessageValidator() {
        this(new FixMessageParser());
    }

    public ValidationResult validateAndExtract(String rawFixMessage) {
        ParsedFixMessage parsed = parser.parse(rawFixMessage);
        List<String> errors = new ArrayList<>(parsed.parseErrors());
        Map<Integer, String> tags = parsed.tags();

        if (tags.isEmpty() && !errors.isEmpty()) {
            log.warn("FIX message parsing failed: {}", errors);
            return ValidationResult.failure(errors);
        }

        validateHeaderAndTrailer(tags, parsed.normalizedMessage(), errors);

        String account = validateAccount(tags, errors);
        OrderSide side = validateSide(tags, errors);
        String ticker = validateTicker(tags, errors);
        BigDecimal quantity = validateQuantity(tags, errors);
        BigDecimal price = validatePrice(tags, errors);

        if (!errors.isEmpty()) {
            log.warn("FIX message validation failed with {} error(s): {}", errors.size(), errors);
            return ValidationResult.failure(errors);
        }

        FixOrderData orderData = FixOrderData.builder()
                .account(account)
                .side(side)
                .ticker(ticker)
                .quantity(quantity)
                .price(price)
                .build();

        log.debug("FIX message validated successfully: {}", orderData);
        return ValidationResult.success(orderData);
    }

    public FixOrderData validateOrThrow(String rawFixMessage) {
        ValidationResult result = validateAndExtract(rawFixMessage);
        if (!result.isValid()) {
            throw new FixValidationException("Invalid FIX message", result.getErrors());
        }
        return result.getOrderData();
    }

    private void validateHeaderAndTrailer(Map<Integer, String> tags, String normalized, List<String> errors) {
        String beginString = tags.get(TAG_BEGIN_STRING);
        if (beginString == null || beginString.isBlank()) {
            errors.add("Missing required header tag 8 (BeginString)");
        } else if (!SUPPORTED_BEGIN_STRINGS.contains(beginString)) {
            errors.add("Unsupported FIX BeginString (tag 8): '" + beginString + "'");
        }

        String msgType = tags.get(TAG_MSG_TYPE);
        if (msgType == null || msgType.isBlank()) {
            errors.add("Missing required header tag 35 (MsgType)");
        }

        if (tags.containsKey(TAG_BODY_LENGTH)) {
            try {
                int bodyLength = Integer.parseInt(tags.get(TAG_BODY_LENGTH));
                if (bodyLength <= 0) {
                    errors.add("Tag 9 (BodyLength) must be greater than zero");
                }
            } catch (NumberFormatException e) {
                errors.add("Tag 9 (BodyLength) must be a valid integer");
            }
        }

        if (tags.containsKey(TAG_CHECKSUM) && normalized != null) {
            String providedChecksum = tags.get(TAG_CHECKSUM);
            int checksumIdx = normalized.lastIndexOf(FixChecksumUtil.SOH + "10=");
            if (checksumIdx > 0) {
                String bodyBeforeChecksum = normalized.substring(0, checksumIdx + 1);
                String expectedChecksum = FixChecksumUtil.calculateChecksum(bodyBeforeChecksum);
                if (!expectedChecksum.equals(providedChecksum)) {
                    errors.add("Invalid CheckSum (tag 10): expected '" + expectedChecksum + "', got '" + providedChecksum + "'");
                }
            }
        }
    }

    private String validateAccount(Map<Integer, String> tags, List<String> errors) {
        String account = tags.get(TAG_ACCOUNT);
        if (account == null || account.isBlank()) {
            errors.add("Missing required tag 1 (Account)");
            return null;
        }
        if (!ACCOUNT_PATTERN.matcher(account).matches()) {
            errors.add("Invalid format for tag 1 (Account): '" + account + "'");
            return null;
        }
        return account;
    }

    private OrderSide validateSide(Map<Integer, String> tags, List<String> errors) {
        String sideCode = tags.get(TAG_SIDE);
        if (sideCode == null || sideCode.isBlank()) {
            errors.add("Missing required tag 54 (Side)");
            return null;
        }
        Optional<OrderSide> side = OrderSide.fromFixCode(sideCode);
        if (side.isEmpty()) {
            errors.add("Invalid value for tag 54 (Side): '" + sideCode + "'");
            return null;
        }
        return side.get();
    }

    private String validateTicker(Map<Integer, String> tags, List<String> errors) {
        String ticker = tags.get(TAG_SYMBOL);
        if (ticker == null || ticker.isBlank()) {
            errors.add("Missing required tag 55 (Symbol/Ticker)");
            return null;
        }
        if (!TICKER_PATTERN.matcher(ticker).matches()) {
            errors.add("Invalid format for tag 55 (Symbol/Ticker): '" + ticker + "'");
            return null;
        }
        return ticker;
    }

    private BigDecimal validateQuantity(Map<Integer, String> tags, List<String> errors) {
        String qtyStr = tags.get(TAG_ORDER_QTY);
        if (qtyStr == null || qtyStr.isBlank()) {
            errors.add("Missing required tag 38 (OrderQty/Quantity)");
            return null;
        }
        try {
            BigDecimal qty = new BigDecimal(qtyStr);
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                errors.add("Tag 38 (OrderQty/Quantity) must be greater than zero: '" + qtyStr + "'");
                return null;
            }
            return qty;
        } catch (NumberFormatException e) {
            errors.add("Invalid numeric value for tag 38 (OrderQty/Quantity): '" + qtyStr + "'");
            return null;
        }
    }

    private BigDecimal validatePrice(Map<Integer, String> tags, List<String> errors) {
        String priceStr = tags.get(TAG_PRICE);
        if (priceStr == null || priceStr.isBlank()) {
            errors.add("Missing required tag 44 (Price)");
            return null;
        }
        try {
            BigDecimal price = new BigDecimal(priceStr);
            if (price.compareTo(BigDecimal.ZERO) <= 0) {
                errors.add("Tag 44 (Price) must be greater than zero: '" + priceStr + "'");
                return null;
            }
            return price;
        } catch (NumberFormatException e) {
            errors.add("Invalid numeric value for tag 44 (Price): '" + priceStr + "'");
            return null;
        }
    }
}
