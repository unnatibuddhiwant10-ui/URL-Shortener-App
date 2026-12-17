package com.urlshortener.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Generates collision-resistant Base62 short codes.
 */
@Component
public class ShortCodeGenerator {

    private static final String BASE62_ALPHABET =
            "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    private final SecureRandom random = new SecureRandom();
    private final int defaultLength;

    public ShortCodeGenerator(@Value("${app.short-code.length:7}") int defaultLength) {
        this.defaultLength = Math.max(4, defaultLength);
    }

    public String generate() {
        return generate(defaultLength);
    }

    public String generate(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            int idx = random.nextInt(BASE62_ALPHABET.length());
            sb.append(BASE62_ALPHABET.charAt(idx));
        }
        return sb.toString();
    }
}
