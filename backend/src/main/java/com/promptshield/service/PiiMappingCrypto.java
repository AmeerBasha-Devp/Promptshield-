package com.promptshield.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@Component
public class PiiMappingCrypto {
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private final ObjectMapper mapper;
    private final String configuredKey;
    private final SecureRandom random = new SecureRandom();

    public PiiMappingCrypto(ObjectMapper mapper, @Value("${app.pii.encryption-key:}") String configuredKey) {
        this.mapper = mapper;
        this.configuredKey = configuredKey == null ? "" : configuredKey.trim();
    }

    public Encrypted encrypt(Map<String, String> mapping, UUID ownerId, UUID conversationId,
                             UUID messageId, String expiresAt) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(aad(ownerId, conversationId, messageId, expiresAt));
            byte[] ciphertext = cipher.doFinal(mapper.writeValueAsBytes(mapping));
            return new Encrypted(Base64.getEncoder().encodeToString(iv), Base64.getEncoder().encodeToString(ciphertext));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to encrypt temporary privacy mapping", ex);
        }
    }

    public Map<String, String> decrypt(String ivBase64, String ciphertextBase64, UUID ownerId,
                                       UUID conversationId, UUID messageId, String expiresAt) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, Base64.getDecoder().decode(ivBase64)));
            cipher.updateAAD(aad(ownerId, conversationId, messageId, expiresAt));
            return mapper.readValue(cipher.doFinal(Base64.getDecoder().decode(ciphertextBase64)), new TypeReference<>() {});
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to decrypt temporary privacy mapping", ex);
        }
    }

    private SecretKeySpec key() {
        try {
            byte[] decoded = Base64.getDecoder().decode(configuredKey);
            if (decoded.length != 32) throw new IllegalStateException("PII_ENCRYPTION_KEY must decode to exactly 32 bytes");
            return new SecretKeySpec(decoded, "AES");
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("PII_ENCRYPTION_KEY must be a valid Base64 value", ex);
        }
    }

    private static byte[] aad(UUID ownerId, UUID conversationId, UUID messageId, String expiresAt) {
        return (ownerId + "|" + conversationId + "|" + messageId + "|" + expiresAt).getBytes(StandardCharsets.UTF_8);
    }

    public record Encrypted(String ivBase64, String ciphertextBase64) {}
}
