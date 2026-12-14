package com.promptshield.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateChatRequest(
        @Size(max = 120, message = "Title must be 120 characters or fewer")
        String title,

        @NotBlank(message = "Model is required")
        @Size(max = 80, message = "Model must be 80 characters or fewer")
        String model
) {
}
