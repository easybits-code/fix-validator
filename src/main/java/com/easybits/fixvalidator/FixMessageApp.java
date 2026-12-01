package com.easybits.fixvalidator;

import com.easybits.fixvalidator.model.ExtractedFixTags;
import com.easybits.fixvalidator.service.FixMessageFileProcessor;
import com.easybits.fixvalidator.service.FixMessageFileProcessor.ProcessedFixMessage;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class FixMessageApp {

    public static final String DEFAULT_RESOURCE = "fix_messages.txt";
    public static final Path DEFAULT_OUTPUT_DIR = Path.of("output");

    public static void main(String[] args) throws IOException {
        String resourceName = args.length > 0 ? args[0] : DEFAULT_RESOURCE;
        Path outputDir = args.length > 1 ? Path.of(args[1]) : DEFAULT_OUTPUT_DIR;

        FixMessageFileProcessor processor = new FixMessageFileProcessor();
        List<ProcessedFixMessage> results = processor.processResource(resourceName, outputDir);

        System.out.printf("Processed %d FIX messages from resource '%s' -> '%s'%n%n",
                results.size(), resourceName, outputDir.toAbsolutePath());

        for (ProcessedFixMessage item : results) {
            ExtractedFixTags tags = item.tags();
            System.out.printf(
                    "Message #%02d (35=%s) | Account(1): %-6s | Ticker(55): %-7s | Side(54): %-4s | Quantity(38): %-4s | Price(44): %-8s | JSON: %s%n",
                    item.messageNumber(),
                    valueOrNA(item.msgType()),
                    valueOrNA(tags.getAccount()),
                    valueOrNA(tags.getTicker()),
                    valueOrNA(tags.getSide()),
                    tags.getQuantity() != null ? tags.getQuantity().toPlainString() : "N/A",
                    tags.getPrice() != null ? tags.getPrice().toPlainString() : "N/A",
                    item.outputFile()
            );
        }
    }

    private static String valueOrNA(String value) {
        return value != null ? value : "N/A";
    }
}
