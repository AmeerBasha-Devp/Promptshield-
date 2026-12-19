package com.promptshield.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PiiMappingCryptoTest {
    private static final String TEST_KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @Test
    void encryptsAndDecryptsMappingWithoutEmbeddingPlaintext() {
        PiiMappingCrypto crypto = new PiiMappingCrypto(new ObjectMapper(), TEST_KEY);
        UUID owner = UUID.randomUUID(), chat = UUID.randomUUID(), message = UUID.randomUUID();
        String expires = "2026-12-17T10:30:00Z";
        Map<String, String> mapping = Map.of("[PERSON_1]", "Alex Morgan", "[PIN_1]", "7319");

        PiiMappingCrypto.Encrypted encrypted = crypto.encrypt(mapping, owner, chat, message, expires);
        assertFalse(encrypted.ciphertextBase64().contains("Alex Morgan"));
        assertFalse(encrypted.ciphertextBase64().contains("7319"));
        assertEquals(mapping, crypto.decrypt(encrypted.ivBase64(), encrypted.ciphertextBase64(), owner, chat, message, expires));
    }

    @Test
    void usesFreshIvAndRejectsTamperingOrDifferentOwner() {
        PiiMappingCrypto crypto = new PiiMappingCrypto(new ObjectMapper(), TEST_KEY);
        UUID owner = UUID.randomUUID(), chat = UUID.randomUUID(), message = UUID.randomUUID();
        String expires = "2026-12-17T10:30:00Z";
        var first = crypto.encrypt(Map.of("[EMAIL_1]", "alex@example.test"), owner, chat, message, expires);
        var second = crypto.encrypt(Map.of("[EMAIL_1]", "alex@example.test"), owner, chat, message, expires);
        assertNotEquals(first.ivBase64(), second.ivBase64());
        assertThrows(IllegalStateException.class, () -> crypto.decrypt(first.ivBase64(), first.ciphertextBase64(),
                UUID.randomUUID(), chat, message, expires));
        assertThrows(IllegalStateException.class, () -> crypto.decrypt(first.ivBase64(), first.ciphertextBase64(),
                owner, chat, message, "2026-12-18T10:30:00Z"));
    }

    @Test
    void requiresExactly32DecodedKeyBytes() {
        PiiMappingCrypto crypto = new PiiMappingCrypto(new ObjectMapper(), "c2hvcnQ=");
        assertThrows(IllegalStateException.class, () -> crypto.encrypt(Map.of("x", "y"),
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "expires"));
    }
}
