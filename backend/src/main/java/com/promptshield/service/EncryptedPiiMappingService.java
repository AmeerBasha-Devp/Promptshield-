package com.promptshield.service;

import com.promptshield.entity.EncryptedPiiMapping;
import com.promptshield.repository.EncryptedPiiMappingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class EncryptedPiiMappingService {
    private final EncryptedPiiMappingRepository repository;
    private final PiiMappingCrypto crypto;
    private final Duration ttl;

    public EncryptedPiiMappingService(EncryptedPiiMappingRepository repository, PiiMappingCrypto crypto,
                                      @Value("${app.pii.mapping-ttl:PT30M}") Duration ttl) {
        if (ttl.isZero() || ttl.isNegative()) throw new IllegalArgumentException("PII mapping TTL must be positive");
        this.repository = repository;
        this.crypto = crypto;
        this.ttl = ttl;
    }

    @Transactional
    public EncryptedPiiMapping store(UUID ownerId, UUID conversationId, UUID messageId, Map<String, String> mapping) {
        if (mapping == null || mapping.isEmpty()) return null;
        Instant expires = Instant.now().plus(ttl);
        String expiresText = expires.toString();
        PiiMappingCrypto.Encrypted encrypted = crypto.encrypt(mapping, ownerId, conversationId, messageId, expiresText);
        return repository.save(new EncryptedPiiMapping(ownerId, conversationId, messageId,
                encrypted.ivBase64(), encrypted.ciphertextBase64(), expires));
    }

    @Transactional(readOnly = true)
    public Map<String, String> load(UUID mappingId, UUID ownerId) {
        EncryptedPiiMapping row = repository.findByIdAndOwnerIdAndExpiresAtAfter(mappingId, ownerId, Instant.now())
                .orElseThrow(() -> new IllegalArgumentException("Temporary mapping not found"));
        return crypto.decrypt(row.getIvBase64(), row.getCiphertextBase64(), row.getOwnerId(),
                row.getConversationId(), row.getSourceMessageId(), row.getExpiresAt().toString());
    }

    @Transactional
    public int deleteForConversation(UUID conversationId) { return repository.deleteForConversation(conversationId); }

    @Scheduled(fixedDelayString = "${app.pii.cleanup-interval:PT5M}")
    @Transactional
    public int purgeExpired() { return repository.deleteExpired(Instant.now()); }
}
