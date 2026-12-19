package com.promptshield.privacy;

import java.time.Instant;

public record PrivacySettingsResponse(PrivacyMode mode, boolean reviewBeforeSend, Instant updatedAt) {}
