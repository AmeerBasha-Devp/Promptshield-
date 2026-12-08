package com.promptshield.entity;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * A JWT that was logged out before it expired. We store only its "jti" (unique id), never the token.
 * Rows are deleted automatically after expiresAt because the token would be rejected anyway.
 */
@Entity
@Table(name = "revoked_tokens", indexes = @Index(name = "idx_revoked_tokens_expires", columnList = "expires_at"))
public class RevokedToken {

    @Id
    @Column(length = 64)
    private String jti;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected RevokedToken() { }

    public RevokedToken(String jti, Instant expiresAt) {
        this.jti = jti;
        this.expiresAt = expiresAt;
    }

    public String getJti() { return jti; }
    public Instant getExpiresAt() { return expiresAt; }
}
