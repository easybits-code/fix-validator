package com.easybits.fixvalidator.parser;

import com.easybits.fixvalidator.util.FixChecksumUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class FixMessageParser {

    public ParsedFixMessage parse(String rawMessage) {
        List<String> parseErrors = new ArrayList<>();
        Map<Integer, String> tags = new LinkedHashMap<>();

        if (rawMessage == null || rawMessage.isBlank()) {
            parseErrors.add("FIX message must not be null or blank");
            return new ParsedFixMessage(tags, parseErrors, null);
        }

        String normalized = FixChecksumUtil.normalizeToSoh(rawMessage.trim());
        String[] fields = normalized.split(String.valueOf(FixChecksumUtil.SOH));

        for (String field : fields) {
            if (field.isEmpty()) {
                continue;
            }
            int eqIndex = field.indexOf('=');
            if (eqIndex <= 0 || eqIndex == field.length() - 1) {
                parseErrors.add("Malformed FIX field: '" + field + "'");
                continue;
            }

            String tagStr = field.substring(0, eqIndex).trim();
            String value = field.substring(eqIndex + 1).trim();

            int tagNumber;
            try {
                tagNumber = Integer.parseInt(tagStr);
                if (tagNumber <= 0) {
                    parseErrors.add("FIX tag must be a positive integer: '" + tagStr + "'");
                    continue;
                }
            } catch (NumberFormatException e) {
                parseErrors.add("Invalid numeric FIX tag: '" + tagStr + "'");
                continue;
            }

            if (tags.containsKey(tagNumber)) {
                parseErrors.add("Duplicate FIX tag detected: " + tagNumber);
            } else {
                tags.put(tagNumber, value);
            }
        }

        return new ParsedFixMessage(tags, parseErrors, normalized);
    }

    public record ParsedFixMessage(
            Map<Integer, String> tags,
            List<String> parseErrors,
            String normalizedMessage
    ) {}
}
