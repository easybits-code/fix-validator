package com.easybits.fixvalidator.util;

import lombok.experimental.UtilityClass;

import java.nio.charset.StandardCharsets;

@UtilityClass
public class FixChecksumUtil {

    public static final char SOH = '\u0001';

    /**
     * Calculates the standard FIX protocol CheckSum (Tag 10):
     * sum of all bytes up to Tag 10 modulo 256, formatted as a 3-digit zero-padded string.
     */
    public String calculateChecksum(String messageWithoutChecksumTag) {
        byte[] bytes = messageWithoutChecksumTag.getBytes(StandardCharsets.US_ASCII);
        int sum = 0;
        for (byte b : bytes) {
            sum += (b & 0xFF);
        }
        int mod = sum % 256;
        return String.format("%03d", mod);
    }

    /**
     * Normalizes a FIX message delimiter (pipe '|' or SOH) to standard SOH (0x01).
     */
    public String normalizeToSoh(String rawMessage) {
        if (rawMessage == null) {
            return null;
        }
        if (rawMessage.indexOf(SOH) >= 0) {
            return rawMessage;
        }
        return rawMessage.replace('|', SOH);
    }
}
