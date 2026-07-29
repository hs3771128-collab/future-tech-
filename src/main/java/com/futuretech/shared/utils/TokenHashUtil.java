package com.futuretech.shared.utils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

public final class TokenHashUtil {

    private static final SecureRandom RANDOM = new SecureRandom();

    private TokenHashUtil() {}

    public static String generateRawToken() {
        byte[] rawBytes = new byte[32];
        RANDOM.nextBytes(rawBytes);
        return HexFormat.of().formatHex(rawBytes);
    }

    public static String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
