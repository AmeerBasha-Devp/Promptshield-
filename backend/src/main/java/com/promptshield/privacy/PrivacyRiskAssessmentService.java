package com.promptshield.privacy;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class PrivacyRiskAssessmentService {
    private static final Map<String, Integer> WEIGHTS = Map.ofEntries(
            Map.entry("API_KEY", 45), Map.entry("CARD", 40), Map.entry("SSN", 40), Map.entry("PIN", 35),
            Map.entry("BANK_ACCOUNT", 40), Map.entry("PASSPORT", 35), Map.entry("DATE_OF_BIRTH", 25),
            Map.entry("ADDRESS", 25), Map.entry("LOCATION", 15), Map.entry("EMAIL", 20),
            Map.entry("PHONE", 15), Map.entry("IP_ADDRESS", 10), Map.entry("PERSON", 10));

    public PrivacyRiskAssessment assess(List<PrivacySanitizeResponse.Detection> detections) {
        int score = Math.min(100, detections.stream()
                .mapToInt(detection -> WEIGHTS.getOrDefault(detection.type(), 5))
                .sum());
        PrivacyRiskAssessment.Level level = levelFor(score);
        return new PrivacyRiskAssessment(score, level, recommendation(level));
    }

    private static PrivacyRiskAssessment.Level levelFor(int score) {
        if (score == 0) return PrivacyRiskAssessment.Level.NONE;
        if (score < 25) return PrivacyRiskAssessment.Level.LOW;
        if (score < 50) return PrivacyRiskAssessment.Level.MODERATE;
        if (score < 75) return PrivacyRiskAssessment.Level.HIGH;
        return PrivacyRiskAssessment.Level.CRITICAL;
    }

    private static String recommendation(PrivacyRiskAssessment.Level level) {
        return switch (level) {
            case NONE -> "No supported sensitive values were detected.";
            case LOW -> "Review the detected value and keep privacy protection enabled.";
            case MODERATE -> "Review the prompt and confirm sensitive values are masked before sending.";
            case HIGH -> "High risk: use Strict mode and review the sanitized prompt before sending.";
            case CRITICAL -> "Critical risk: remove unnecessary sensitive data and use Strict mode before sending.";
        };
    }
}
