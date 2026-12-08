package com.promptshield.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Only the name can be changed. Email/role are deliberately not editable here (prevents privilege escalation). */
public record UpdateProfileRequest(
        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 100, message = "Name must be 2-100 characters")
        @Pattern(regexp = "^[\\p{L}0-9 .'-]+$", message = "Name contains invalid characters")
        String name
) {
}
