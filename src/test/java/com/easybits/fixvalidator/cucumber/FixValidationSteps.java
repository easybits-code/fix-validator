package com.easybits.fixvalidator.cucumber;

import com.easybits.fixvalidator.cucumber.RandomFixMessageGenerator.GeneratedFixCase;
import com.easybits.fixvalidator.model.FixOrderData;
import com.easybits.fixvalidator.model.OrderSide;
import com.easybits.fixvalidator.model.ValidationResult;
import com.easybits.fixvalidator.validator.FixMessageValidator;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
public class FixValidationSteps {

    private final FixMessageValidator validator = new FixMessageValidator();
    private String singleRawMessage;
    private ValidationResult singleResult;

    private List<GeneratedFixCase> generatedCases;
    private List<ValidationResult> batchResults;

    @Given("a single raw FIX message {string}")
    public void aSingleRawFixMessage(String rawMessage) {
        this.singleRawMessage = rawMessage;
    }

    @When("the FIX message is validated and parsed")
    public void theFixMessageIsValidatedAndParsed() {
        this.singleResult = validator.validateAndExtract(singleRawMessage);
    }

    @Then("the validation succeeds with account {string}, side {string}, ticker {string}, quantity {string}, and price {string}")
    public void theValidationSucceedsWithExtractedFields(
            String expectedAccount,
            String expectedSide,
            String expectedTicker,
            String expectedQuantity,
            String expectedPrice
    ) {
        assertTrue(singleResult.isValid(), () -> "Expected valid FIX message but got errors: " + singleResult.getErrors());
        FixOrderData data = singleResult.getOrderData();
        assertNotNull(data);
        assertEquals(expectedAccount, data.getAccount());
        assertEquals(OrderSide.valueOf(expectedSide), data.getSide());
        assertEquals(expectedTicker, data.getTicker());
        assertEquals(0, new BigDecimal(expectedQuantity).compareTo(data.getQuantity()));
        assertEquals(0, new BigDecimal(expectedPrice).compareTo(data.getPrice()));
    }

    @Then("the validation fails containing error {string}")
    public void theValidationFailsContainingError(String expectedError) {
        assertFalse(singleResult.isValid(), "Expected validation to fail, but it succeeded");
        assertTrue(
                singleResult.getErrors().stream().anyMatch(err -> err.contains(expectedError)),
                () -> "Expected error containing '" + expectedError + "' in " + singleResult.getErrors()
        );
    }

    @Given("{int} randomly generated valid FIX order messages with seed {long}")
    public void randomlyGeneratedValidFixOrderMessages(int count, long seed) {
        RandomFixMessageGenerator generator = new RandomFixMessageGenerator(seed);
        this.generatedCases = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            generatedCases.add(generator.generateValidCase(i));
        }
    }

    @Given("{int} randomly generated mixed valid and invalid FIX messages with seed {long}")
    public void randomlyGeneratedMixedFixMessages(int count, long seed) {
        RandomFixMessageGenerator generator = new RandomFixMessageGenerator(seed);
        this.generatedCases = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            if (i % 2 == 0) {
                generatedCases.add(generator.generateValidCase(i));
            } else {
                generatedCases.add(generator.generateInvalidCase(i));
            }
        }
    }

    @When("all generated FIX messages are processed by the validator")
    public void allGeneratedFixMessagesAreProcessed() {
        this.batchResults = new ArrayList<>(generatedCases.size());
        for (GeneratedFixCase testCase : generatedCases) {
            batchResults.add(validator.validateAndExtract(testCase.rawMessage()));
        }
    }

    @Then("all {int} messages pass validation and match their expected account, side, ticker, quantity, and price")
    public void allMessagesPassValidationAndMatchExpectedFields(int expectedCount) {
        assertEquals(expectedCount, batchResults.size());
        for (int i = 0; i < expectedCount; i++) {
            GeneratedFixCase testCase = generatedCases.get(i);
            ValidationResult result = batchResults.get(i);
            int caseIndex = i;

            assertTrue(result.isValid(), () -> "Case #" + caseIndex + " failed unexpectedly: " + result.getErrors());
            FixOrderData actual = result.getOrderData();
            FixOrderData expected = testCase.expectedOrder();

            assertEquals(expected.getAccount(), actual.getAccount(), "Account mismatch at case #" + caseIndex);
            assertEquals(expected.getSide(), actual.getSide(), "Side mismatch at case #" + caseIndex);
            assertEquals(expected.getTicker(), actual.getTicker(), "Ticker mismatch at case #" + caseIndex);
            assertEquals(0, expected.getQuantity().compareTo(actual.getQuantity()), "Quantity mismatch at case #" + caseIndex);
            assertEquals(0, expected.getPrice().compareTo(actual.getPrice()), "Price mismatch at case #" + caseIndex);
        }
        log.info("Successfully validated all {} random valid FIX order cases!", expectedCount);
    }

    @Then("all {int} mixed messages produce the exact expected valid or invalid outcomes")
    public void allMixedMessagesProduceExpectedOutcomes(int expectedCount) {
        assertEquals(expectedCount, batchResults.size());
        int validCount = 0;
        int invalidCount = 0;

        for (int i = 0; i < expectedCount; i++) {
            GeneratedFixCase testCase = generatedCases.get(i);
            ValidationResult result = batchResults.get(i);
            int caseIndex = i;

            if (testCase.shouldBeValid()) {
                validCount++;
                assertTrue(result.isValid(), () -> "Valid case #" + caseIndex + " failed: " + result.getErrors());
                assertEquals(testCase.expectedOrder().getAccount(), result.getOrderData().getAccount());
                assertEquals(testCase.expectedOrder().getSide(), result.getOrderData().getSide());
                assertEquals(testCase.expectedOrder().getTicker(), result.getOrderData().getTicker());
                assertEquals(0, testCase.expectedOrder().getQuantity().compareTo(result.getOrderData().getQuantity()));
                assertEquals(0, testCase.expectedOrder().getPrice().compareTo(result.getOrderData().getPrice()));
            } else {
                invalidCount++;
                assertFalse(result.isValid(), () -> "Invalid case #" + caseIndex + " unexpectedly passed: " + testCase.rawMessage());
                assertTrue(
                        result.getErrors().stream().anyMatch(e -> e.contains(testCase.expectedErrorSubstring())),
                        () -> "Case #" + caseIndex + " expected error '" + testCase.expectedErrorSubstring() + "' but got " + result.getErrors()
                );
            }
        }
        log.info("Verified {} mixed random FIX cases ({} valid, {} invalid)", expectedCount, validCount, invalidCount);
    }
}
