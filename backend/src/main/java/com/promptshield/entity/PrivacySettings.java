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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "privacy_settings", uniqueConstraints =
        @UniqueConstraint(name = "uk_privacy_settings_user", columnNames = "user_id"))
public class PrivacySettings {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "privacy_mode", nullable = false, length = 16)
    private PrivacyMode mode = PrivacyMode.STRICT;

    @Column(name = "review_before_send", nullable = false)
    private boolean reviewBeforeSend = true;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PrivacySettings() {}

    public PrivacySettings(User user) { this.user = user; }

    @PrePersist
    @PreUpdate
    void touch() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public PrivacyMode getMode() { return mode; }
    public void setMode(PrivacyMode mode) { this.mode = mode; }
    public boolean isReviewBeforeSend() { return reviewBeforeSend; }
    public void setReviewBeforeSend(boolean reviewBeforeSend) { this.reviewBeforeSend = reviewBeforeSend; }
    public Instant getUpdatedAt() { return updatedAt; }
}
