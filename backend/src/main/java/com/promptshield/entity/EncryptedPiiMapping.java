package com.promptshield.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "encrypted_pii_mappings", indexes = {
        @Index(name = "idx_pii_mapping_expiry", columnList = "expires_at"),
        @Index(name = "idx_pii_mapping_owner_expiry", columnList = "owner_id,expires_at")
})
public class EncryptedPiiMapping {
    @Id
    private UUID id;
    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;
    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;
    @Column(name = "source_message_id", nullable = false)
    private UUID sourceMessageId;
    @Column(name = "iv_base64", nullable = false, length = 32)
    private String ivBase64;
    @Column(name = "ciphertext_base64", nullable = false, length = 24000)
    private String ciphertextBase64;
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected EncryptedPiiMapping() {}

    public EncryptedPiiMapping(UUID ownerId, UUID conversationId, UUID sourceMessageId,
                               String ivBase64, String ciphertextBase64, Instant expiresAt) {
        this.ownerId = ownerId;
        this.conversationId = conversationId;
        this.sourceMessageId = sourceMessageId;
        this.ivBase64 = ivBase64;
        this.ciphertextBase64 = ciphertextBase64;
        this.expiresAt = expiresAt;
    }

    @PrePersist
    void onCreate() { id = id == null ? UUID.randomUUID() : id; createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public UUID getConversationId() { return conversationId; }
    public UUID getSourceMessageId() { return sourceMessageId; }
    public String getIvBase64() { return ivBase64; }
    public String getCiphertextBase64() { return ciphertextBase64; }
    public Instant getExpiresAt() { return expiresAt; }
}
