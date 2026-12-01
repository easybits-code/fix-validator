package com.easybits.fixvalidator.service;

import com.easybits.fixvalidator.model.ExtractedFixTags;
import com.easybits.fixvalidator.service.FixMessageFileProcessor.ProcessedFixMessage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FixMessageFileProcessorTest {

    @TempDir
    Path tempOutputDir;

    @Test
    void processesAll30FixMessagesFromResourceAndWritesJsonFiles() throws Exception {
        FixMessageFileProcessor processor = new FixMessageFileProcessor();
        List<ProcessedFixMessage> results = processor.processResource("fix_messages.txt", tempOutputDir);

        assertEquals(30, results.size(), "Expected 30 FIX messages in fix_messages.txt");

        ProcessedFixMessage first = results.get(0);
        ExtractedFixTags firstTags = first.tags();
        assertEquals("ACCT01", firstTags.getAccount());
        assertEquals("BTCUSDT", firstTags.getTicker());
        assertEquals("BUY", firstTags.getSide());
        assertEquals(0, new BigDecimal("10").compareTo(firstTags.getQuantity()));
        assertEquals(0, new BigDecimal("42000.00").compareTo(firstTags.getPrice()));

        ProcessedFixMessage marketOrder = results.get(25);
        assertEquals("ACCT01", marketOrder.tags().getAccount());
        assertEquals("BTCUSDT", marketOrder.tags().getTicker());
        assertEquals("BUY", marketOrder.tags().getSide());
        assertEquals(0, new BigDecimal("3").compareTo(marketOrder.tags().getQuantity()));
        assertNull(marketOrder.tags().getPrice());

        ObjectMapper mapper = new ObjectMapper();
        for (int i = 1; i <= 30; i++) {
            Path jsonFile = tempOutputDir.resolve(String.format("message_%02d.json", i));
            assertTrue(Files.exists(jsonFile), "Missing JSON file: " + jsonFile);
            JsonNode node = mapper.readTree(jsonFile.toFile());
            assertTrue(node.has("account"));
            assertTrue(node.has("ticker"));
            assertTrue(node.has("side"));
            assertTrue(node.has("quantity"));
            assertTrue(node.has("price"));
        }
    }
}
