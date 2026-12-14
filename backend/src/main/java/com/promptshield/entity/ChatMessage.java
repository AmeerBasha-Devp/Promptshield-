package com.promptshield.entity;

import com.promptshield.privacy.PrivacyMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false)
    private ChatConversation conversation;

    @Column(nullable = false, length = 16)
    private String role;

    @Column(nullable = false, length = 16000)
    private String content;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(length = 80)
    private String model;

    @Enumerated(EnumType.STRING)
    @Column(name = "privacy_mode", length = 16)
    private PrivacyMode privacyMode;

    @Column(name = "pii_count")
    private Integer piiCount;

    protected ChatMessage() {
    }

    public ChatMessage(ChatConversation conversation, String role, String content, String model,
                       PrivacyMode privacyMode, Integer piiCount) {
        this.conversation = conversation;
        this.role = role;
        this.content = content;
        this.model = model;
        this.privacyMode = privacyMode;
        this.piiCount = piiCount;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public ChatConversation getConversation() { return conversation; }
    public String getRole() { return role; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
    public String getModel() { return model; }
    public PrivacyMode getPrivacyMode() { return privacyMode; }
    public Integer getPiiCount() { return piiCount; }
}
