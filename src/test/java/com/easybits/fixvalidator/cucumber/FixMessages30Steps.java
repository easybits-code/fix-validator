package com.easybits.fixvalidator.cucumber;

import com.easybits.fixvalidator.model.ExtractedFixTags;
import com.easybits.fixvalidator.model.FixOrderData;
import com.easybits.fixvalidator.model.OrderSide;
import com.easybits.fixvalidator.model.ValidationResult;
import com.easybits.fixvalidator.parser.FixMessageParser;
import com.easybits.fixvalidator.parser.FixMessageParser.ParsedFixMessage;
import com.easybits.fixvalidator.service.FixMessageFileProcessor;
import com.easybits.fixvalidator.service.FixMessageFileProcessor.ProcessedFixMessage;
import com.easybits.fixvalidator.util.FixChecksumUtil;
import com.easybits.fixvalidator.validator.FixMessageValidator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

public class FixMessages30Steps {

    private final FixMessageParser parser = new FixMessageParser();
    private final FixMessageValidator validator = new FixMessageValidator();
    private final FixMessageFileProcessor fileProcessor = new FixMessageFileProcessor();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private String resourceName;
    private Path tempOutputDir;
    private List<ProcessedFixMessage> allProcessed;

    private int currentMessageNumber;
    private String currentRawMessage;
    private ParsedFixMessage currentParsed;
    private ProcessedFixMessage currentProcessed;
    private ValidationResult currentValidation;

    @After
    public void cleanupTempDir() throws IOException {
        if (tempOutputDir != null && Files.exists(tempOutputDir)) {
            try (Stream<Path> walk = Files.walk(tempOutputDir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException ignored) {
                    }
                });
            }
            tempOutputDir = null;
        }
    }

    @Given("the FIX messages resource {string}")
    public void theFixMessagesResource(String resourceName) {
        this.resourceName = resourceName;
    }

    @When("all messages in the resource are processed to a temporary output directory")
    public void allMessagesInTheResourceAreProcessedToTempDir() throws IOException {
        this.tempOutputDir = Files.createTempDirectory("fix-cucumber-all-");
        this.allProcessed = fileProcessor.processResource(resourceName, tempOutputDir);
    }

    @Then("{int} FIX messages are processed and {int} JSON files are created")
    public void fixMessagesAreProcessedAndJsonFilesCreated(int expectedCount, int expectedFiles) {
        assertNotNull(allProcessed);
        assertEquals(expectedCount, allProcessed.size());
        for (int i = 1; i <= expectedFiles; i++) {
            Path expectedFile = tempOutputDir.resolve(String.format("message_%02d.json", i));
            assertTrue(Files.exists(expectedFile), "Expected JSON output file: " + expectedFile);
        }
    }

    @Then("every message in {string} has zero parse errors and a valid raw pipe-delimited FIX checksum")
    public void everyMessageHasZeroParseErrorsAndValidRawChecksum(String resource) throws IOException {
        List<String> rawMessages = fileProcessor.readFixMessagesFromResource(resource);
        for (int i = 0; i < rawMessages.size(); i++) {
            int msgNum = i + 1;
            String raw = rawMessages.get(i);
            ParsedFixMessage parsed = parser.parse(raw);
            assertTrue(parsed.parseErrors().isEmpty(),
                    () -> "Message #" + msgNum + " had parse errors: " + parsed.parseErrors());
            assertRawPipeChecksumValid(msgNum, raw, parsed);
        }
    }

    @Given("FIX message #{int} from resource {string}")
    public void fixMessageNumberFromResource(int messageNumber, String resourceName) throws IOException {
        this.resourceName = resourceName;
        this.currentMessageNumber = messageNumber;
        List<String> rawMessages = fileProcessor.readFixMessagesFromResource(resourceName);
        assertTrue(messageNumber >= 1 && messageNumber <= rawMessages.size(),
                () -> "Message #" + messageNumber + " out of range (1.." + rawMessages.size() + ")");
        this.currentRawMessage = rawMessages.get(messageNumber - 1);
    }

    @When("the FIX message is extracted and validated")
    public void theFixMessageIsExtractedAndValidated() throws IOException {
        this.currentParsed = parser.parse(currentRawMessage);
        this.currentValidation = validator.validateAndExtract(currentRawMessage);
        this.tempOutputDir = Files.createTempDirectory("fix-cucumber-msg-" + currentMessageNumber + "-");
        List<ProcessedFixMessage> processed = fileProcessor.processResource(resourceName, tempOutputDir);
        this.currentProcessed = processed.get(currentMessageNumber - 1);
    }

    @Then("the message type is {string} and raw pipe-delimited checksum is valid")
    public void theMessageTypeIsAndRawChecksumIsValid(String expectedMsgType) {
        assertTrue(currentParsed.parseErrors().isEmpty(),
                () -> "Parse errors for message #" + currentMessageNumber + ": " + currentParsed.parseErrors());
        assertEquals(expectedMsgType, currentParsed.tags().get(FixMessageValidator.TAG_MSG_TYPE));
        assertEquals(expectedMsgType, currentProcessed.msgType());
        assertRawPipeChecksumValid(currentMessageNumber, currentRawMessage, currentParsed);
    }

    @Then("the extracted tags match account {string}, ticker {string}, side {string}, quantity {string}, and price {string}")
    public void theExtractedTagsMatch(
            String expectedAccount,
            String expectedTicker,
            String expectedSide,
            String expectedQuantity,
            String expectedPrice
    ) {
        ExtractedFixTags tags = currentProcessed.tags();
        assertNullableEquals(expectedAccount, tags.getAccount(), "account");
        assertNullableEquals(expectedTicker, tags.getTicker(), "ticker");
        assertNullableEquals(expectedSide, tags.getSide(), "side");
        assertNullableBigDecimalEquals(expectedQuantity, tags.getQuantity(), "quantity");
        assertNullableBigDecimalEquals(expectedPrice, tags.getPrice(), "price");
    }

    @Then("the generated JSON file for message #{int} matches the extracted tags")
    public void theGeneratedJsonFileMatchesExtractedTags(int messageNumber) throws IOException {
        Path expectedFile = tempOutputDir.resolve(String.format("message_%02d.json", messageNumber));
        assertTrue(Files.exists(expectedFile), "Missing JSON file: " + expectedFile);
        JsonNode node = objectMapper.readTree(expectedFile.toFile());
        ExtractedFixTags tags = currentProcessed.tags();

        assertJsonTextOrNull(node.get("account"), tags.getAccount(), "account");
        assertJsonTextOrNull(node.get("ticker"), tags.getTicker(), "ticker");
        assertJsonTextOrNull(node.get("side"), tags.getSide(), "side");
        assertJsonDecimalOrNull(node.get("quantity"), tags.getQuantity(), "quantity");
        assertJsonDecimalOrNull(node.get("price"), tags.getPrice(), "price");
    }

    @Then("the validator outcome is {string} with expected errors {string}")
    public void theValidatorOutcomeIs(String expectedOutcome, String expectedErrors) {
        if ("VALID".equalsIgnoreCase(expectedOutcome)) {
            assertTrue(currentValidation.isValid(),
                    () -> "Expected message #" + currentMessageNumber + " to be valid, but got errors: " + currentValidation.getErrors());
            FixOrderData orderData = currentValidation.getOrderData();
            ExtractedFixTags tags = currentProcessed.tags();
            assertNotNull(orderData);
            assertEquals(tags.getAccount(), orderData.getAccount());
            assertEquals(tags.getTicker(), orderData.getTicker());
            assertEquals(OrderSide.valueOf(tags.getSide()), orderData.getSide());
            assertEquals(0, tags.getQuantity().compareTo(orderData.getQuantity()));
            assertEquals(0, tags.getPrice().compareTo(orderData.getPrice()));
        } else if ("INVALID".equalsIgnoreCase(expectedOutcome)) {
            assertFalse(currentValidation.isValid(),
                    () -> "Expected message #" + currentMessageNumber + " to be invalid, but it passed");
            String[] expectedParts = expectedErrors.split(";");
            int expectedErrorCount = 0;
            for (String part : expectedParts) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    expectedErrorCount++;
                    assertTrue(
                            currentValidation.getErrors().stream().anyMatch(e -> e.contains(trimmed)),
                            () -> "Message #" + currentMessageNumber + " expected error containing '" + trimmed
                                    + "' in " + currentValidation.getErrors()
                    );
                }
            }
            assertEquals(expectedErrorCount, currentValidation.getErrors().size(),
                    () -> "Unexpected error count for message #" + currentMessageNumber + ": " + currentValidation.getErrors());
        } else {
            fail("Unknown expectedOutcome: " + expectedOutcome);
        }
    }

    private void assertRawPipeChecksumValid(int msgNum, String rawMessage, ParsedFixMessage parsed) {
        String providedChecksum = parsed.tags().get(FixMessageValidator.TAG_CHECKSUM);
        assertNotNull(providedChecksum, "Missing tag 10 checksum for message #" + msgNum);
        int checksumIdx = rawMessage.lastIndexOf("|10=");
        assertTrue(checksumIdx > 0, "Could not locate |10= in raw message #" + msgNum);
        String expectedChecksum = FixChecksumUtil.calculateChecksum(rawMessage.substring(0, checksumIdx + 1));
        assertEquals(expectedChecksum, providedChecksum, "Raw pipe-delimited checksum mismatch for message #" + msgNum);
    }

    private void assertNullableEquals(String expected, String actual, String field) {
        if ("null".equalsIgnoreCase(expected)) {
            assertNull(actual, "Expected null for " + field);
        } else {
            assertEquals(expected, actual, "Mismatch for " + field);
        }
    }

    private void assertNullableBigDecimalEquals(String expected, BigDecimal actual, String field) {
        if ("null".equalsIgnoreCase(expected)) {
            assertNull(actual, "Expected null for " + field);
        } else {
            assertNotNull(actual, "Expected non-null " + field);
            assertEquals(0, new BigDecimal(expected).compareTo(actual), "Mismatch for " + field);
        }
    }

    private void assertJsonTextOrNull(JsonNode node, String expected, String field) {
        assertNotNull(node, "Missing JSON field " + field);
        if (expected == null) {
            assertTrue(node.isNull(), "Expected JSON null for " + field);
        } else {
            assertEquals(expected, node.asText(), "JSON mismatch for " + field);
        }
    }

    private void assertJsonDecimalOrNull(JsonNode node, BigDecimal expected, String field) {
        assertNotNull(node, "Missing JSON field " + field);
        if (expected == null) {
            assertTrue(node.isNull(), "Expected JSON null for " + field);
        } else {
            assertEquals(0, expected.compareTo(node.decimalValue()), "JSON mismatch for " + field);
        }
    }
}
