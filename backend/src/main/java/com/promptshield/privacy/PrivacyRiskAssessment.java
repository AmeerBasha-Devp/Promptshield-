package com.promptshield.privacy;

public record PrivacyRiskAssessment(int score, Level level, String recommendation) {
    public enum Level { NONE, LOW, MODERATE, HIGH, CRITICAL }
}
