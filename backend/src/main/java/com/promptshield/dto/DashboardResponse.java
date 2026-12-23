package com.promptshield.dto;

import com.promptshield.entity.ChatRequestEvent;
import com.promptshield.privacy.PrivacyMode;

import java.time.Instant;
import java.util.List;

public record DashboardResponse(
        long totalRequests,
        long completedRequests,
        long failedRequests,
        long processingRequests,
        long conversations,
        long detectedEntities,
        PrivacyMode privacyMode,
        boolean reviewBeforeSend,
        List<ProviderUsage> providerUsage,
        List<RequestActivity> recentRequests
) {
    public record ProviderUsage(String modelId, String provider, long requests) {}
    public record RequestActivity(Instant createdAt, String modelId, String provider,
                                  PrivacyMode privacyMode, int piiCount,
                                  ChatRequestEvent.Status status, String errorCode, String errorSummary) {}
}
