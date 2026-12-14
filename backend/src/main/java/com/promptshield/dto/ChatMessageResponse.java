package com.promptshield.dto;

import com.promptshield.privacy.PrivacyMode;

import java.time.Instant;
import java.util.UUID;

public record ChatMessageResponse(
        UUID id,
        String role,
        String content,
        Instant createdAt,
        String model,
        PrivacyDetails privacy
) {
    public record PrivacyDetails(PrivacyMode mode, int piiCount) {
    }
}
