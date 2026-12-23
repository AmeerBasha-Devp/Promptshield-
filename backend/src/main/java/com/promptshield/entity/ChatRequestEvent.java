package com.promptshield.entity;

import com.promptshield.privacy.PrivacyMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Index;

import java.time.Instant;
import java.util.UUID;

/** Minimal request telemetry. It never stores prompt/response text or provider error bodies. */
@Entity
@Table(name = "chat_request_events", indexes = {
        @Index(name = "idx_request_events_owner_created", columnList = "owner_id, created_at"),
        @Index(name = "idx_request_events_conversation", columnList = "conversation_id")
})
public class ChatRequestEvent {
    public enum Status { PROCESSING, COMPLETED, FAILED }

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;

    @Column(name = "model_id", nullable = false, length = 80)
    private String modelId;

    @Enumerated(EnumType.STRING)
    @Column(name = "privacy_mode", nullable = false, length = 16)
    private PrivacyMode privacyMode;

    @Column(name = "pii_count", nullable = false)
    private int piiCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status;

    @Column(name = "error_code", length = 32)
    private String errorCode;

    @Column(name = "error_summary", length = 120)
    private String errorSummary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected ChatRequestEvent() {}

    public ChatRequestEvent(UUID id, UUID ownerId, UUID conversationId, String modelId,
                            PrivacyMode privacyMode, int piiCount) {
        this.id = id;
        this.ownerId = ownerId;
        this.conversationId = conversationId;
        this.modelId = modelId;
        this.privacyMode = privacyMode;
        this.piiCount = piiCount;
        this.status = Status.PROCESSING;
    }

    @PrePersist
    void onCreate() { if (createdAt == null) createdAt = Instant.now(); }

    public void complete() {
        status = Status.COMPLETED;
        completedAt = Instant.now();
        errorCode = null;
        errorSummary = null;
    }

    public void fail(int statusCode) {
        status = Status.FAILED;
        completedAt = Instant.now();
        errorCode = "HTTP_" + statusCode;
        errorSummary = "Provider request failed.";
    }

    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public UUID getConversationId() { return conversationId; }
    public String getModelId() { return modelId; }
    public PrivacyMode getPrivacyMode() { return privacyMode; }
    public int getPiiCount() { return piiCount; }
    public Status getStatus() { return status; }
    public String getErrorCode() { return errorCode; }
    public String getErrorSummary() { return errorSummary; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCompletedAt() { return completedAt; }
}
