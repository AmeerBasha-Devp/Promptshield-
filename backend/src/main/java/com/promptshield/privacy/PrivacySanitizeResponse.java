package com.promptshield.privacy;

import java.util.List;

public record PrivacySanitizeResponse(
        String sanitizedText,
        int piiCount,
        List<Detection> detections,
        PrivacyRiskAssessment riskAssessment
) {
    public record Detection(String type, String placeholder) {
    }
}
