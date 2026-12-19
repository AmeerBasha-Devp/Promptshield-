package com.promptshield.dto;

import com.promptshield.privacy.PrivacyMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SendChatMessageRequest(
        @NotBlank(message = "Content is required")
        @Size(max = 8000, message = "Content must be 8000 characters or fewer")
        String content,

        @Size(max = 8000, message = "Reviewed content must be 8000 characters or fewer")
        String reviewedContent,

        @NotBlank(message = "Model is required")
        @Size(max = 80, message = "Model must be 80 characters or fewer")
        String model,

        @NotNull(message = "Privacy mode is required")
        PrivacyMode privacyMode,

        boolean reviewed
) {
}
