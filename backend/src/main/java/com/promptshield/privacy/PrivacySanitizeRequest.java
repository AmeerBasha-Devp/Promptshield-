package com.promptshield.privacy;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PrivacySanitizeRequest(
        @NotBlank(message = "Text is required")
        @Size(max = 8000, message = "Text must be 8000 characters or fewer")
        String text,

        @NotNull(message = "Privacy mode is required")
        PrivacyMode mode
) {
}
