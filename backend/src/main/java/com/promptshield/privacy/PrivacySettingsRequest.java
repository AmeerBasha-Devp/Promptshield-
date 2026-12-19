package com.promptshield.privacy;

import jakarta.validation.constraints.NotNull;

public record PrivacySettingsRequest(
        @NotNull(message = "Privacy mode is required") PrivacyMode mode,
        @NotNull(message = "Review preference is required") Boolean reviewBeforeSend
) {}
