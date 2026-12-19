package com.promptshield.privacy;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PrivacyRiskAssessmentServiceTest {
    private final PrivacyRiskAssessmentService service = new PrivacyRiskAssessmentService();

    @Test
    void noDetectionsHaveNoRisk() {
        var result = service.assess(List.of());
        assertEquals(0, result.score());
        assertEquals(PrivacyRiskAssessment.Level.NONE, result.level());
    }

    @Test
    void scoresSensitiveDetectionsAndAssignsHighLevel() {
        var result = service.assess(List.of(
                new PrivacySanitizeResponse.Detection("PERSON", "[PERSON_1]"),
                new PrivacySanitizeResponse.Detection("PIN", "[PIN_1]"),
                new PrivacySanitizeResponse.Detection("EMAIL", "[EMAIL_1]")));
        assertEquals(65, result.score());
        assertEquals(PrivacyRiskAssessment.Level.HIGH, result.level());
    }

    @Test
    void capsScoreAtOneHundredAndMarksCritical() {
        var detections = java.util.stream.IntStream.range(0, 4)
                .mapToObj(i -> new PrivacySanitizeResponse.Detection("API_KEY", "[API_KEY_" + i + "]"))
                .toList();
        var result = service.assess(detections);
        assertEquals(100, result.score());
        assertEquals(PrivacyRiskAssessment.Level.CRITICAL, result.level());
    }
}
