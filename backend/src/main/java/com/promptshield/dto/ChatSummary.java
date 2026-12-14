package com.promptshield.dto;

import java.time.Instant;
import java.util.UUID;

public record ChatSummary(UUID id, String title, String model, Instant updatedAt) {
}
