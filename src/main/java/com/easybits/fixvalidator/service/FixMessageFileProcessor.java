package com.easybits.fixvalidator.service;

import com.easybits.fixvalidator.model.ExtractedFixTags;
import com.easybits.fixvalidator.model.OrderSide;
import com.easybits.fixvalidator.parser.FixMessageParser;
import com.easybits.fixvalidator.parser.FixMessageParser.ParsedFixMessage;
import com.easybits.fixvalidator.validator.FixMessageValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class FixMessageFileProcessor {

    private final FixMessageParser parser;
    private final ObjectMapper objectMapper;

    public FixMessageFileProcessor() {
        this(new FixMessageParser(), new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT));
    }

    public FixMessageFileProcessor(FixMessageParser parser, ObjectMapper objectMapper) {
        this.parser = parser;
        this.objectMapper = objectMapper;
    }

    public List<ProcessedFixMessage> processResource(String resourceName, Path outputDirectory) throws IOException {
        List<String> rawMessages = readFixMessagesFromResource(resourceName);
        Files.createDirectories(outputDirectory);

        List<ProcessedFixMessage> processedMessages = new ArrayList<>();
        int total = rawMessages.size();
        int width = Math.max(2, String.valueOf(total).length());

        for (int i = 0; i < total; i++) {
            int messageNumber = i + 1;
            String rawMessage = rawMessages.get(i);
            ParsedFixMessage parsed = parser.parse(rawMessage);
            Map<Integer, String> tags = parsed.tags();

            ExtractedFixTags extracted = extractTags(tags);
            String msgType = tags.get(FixMessageValidator.TAG_MSG_TYPE);
            String fileName = String.format("message_%0" + width + "d.json", messageNumber);
            Path outputFile = outputDirectory.resolve(fileName);

            objectMapper.writeValue(outputFile.toFile(), extracted);
            processedMessages.add(new ProcessedFixMessage(messageNumber, msgType, extracted, outputFile));
        }

        return processedMessages;
    }

    public List<String> readFixMessagesFromResource(String resourceName) throws IOException {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        try (InputStream inputStream = classLoader.getResourceAsStream(resourceName)) {
            if (inputStream == null) {
                throw new IOException("Resource not found on classpath: " + resourceName);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                List<String> messages = new ArrayList<>();
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                        continue;
                    }
                    messages.add(trimmed);
                }
                return messages;
            }
        }
    }

    private ExtractedFixTags extractTags(Map<Integer, String> tags) {
        String account = blankToNull(tags.get(FixMessageValidator.TAG_ACCOUNT));
        String ticker = blankToNull(tags.get(FixMessageValidator.TAG_SYMBOL));
        String side = resolveSide(tags.get(FixMessageValidator.TAG_SIDE));
        BigDecimal quantity = parseBigDecimal(tags.get(FixMessageValidator.TAG_ORDER_QTY));
        BigDecimal price = parseBigDecimal(tags.get(FixMessageValidator.TAG_PRICE));

        return ExtractedFixTags.builder()
                .account(account)
                .ticker(ticker)
                .side(side)
                .quantity(quantity)
                .price(price)
                .build();
    }

    private String resolveSide(String rawSide) {
        if (rawSide == null || rawSide.isBlank()) {
            return null;
        }
        return OrderSide.fromFixCode(rawSide)
                .map(Enum::name)
                .orElse(rawSide.trim());
    }

    private BigDecimal parseBigDecimal(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    public record ProcessedFixMessage(
            int messageNumber,
            String msgType,
            ExtractedFixTags tags,
            Path outputFile
    ) {}
}
