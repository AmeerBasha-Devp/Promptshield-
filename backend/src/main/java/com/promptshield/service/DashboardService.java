package com.promptshield.service;

import com.promptshield.dto.AiModelResponse;
import com.promptshield.dto.DashboardResponse;
import com.promptshield.entity.ChatRequestEvent;
import com.promptshield.entity.PrivacySettings;
import com.promptshield.entity.User;
import com.promptshield.privacy.PrivacyMode;
import com.promptshield.repository.ChatConversationRepository;
import com.promptshield.repository.ChatRequestEventRepository;
import com.promptshield.repository.PrivacySettingsRepository;
import com.promptshield.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DashboardService {
    private final UserRepository users;
    private final ChatConversationRepository conversations;
    private final ChatRequestEventRepository events;
    private final PrivacySettingsRepository settings;
    private final AiProviderGateway aiProvider;

    public DashboardService(UserRepository users, ChatConversationRepository conversations,
                            ChatRequestEventRepository events, PrivacySettingsRepository settings,
                            AiProviderGateway aiProvider) {
        this.users = users;
        this.conversations = conversations;
        this.events = events;
        this.settings = settings;
        this.aiProvider = aiProvider;
    }

    @Transactional(readOnly = true)
    public DashboardResponse get(String email) {
        User owner = users.findByEmail(email).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User session is invalid"));
        UUID ownerId = owner.getId();
        long completed = events.countByOwnerIdAndStatus(ownerId, ChatRequestEvent.Status.COMPLETED);
        long failed = events.countByOwnerIdAndStatus(ownerId, ChatRequestEvent.Status.FAILED);
        long processing = events.countByOwnerIdAndStatus(ownerId, ChatRequestEvent.Status.PROCESSING);

        Map<String, AiModelResponse> catalog = aiProvider.models().stream()
                .collect(Collectors.toMap(AiModelResponse::id, Function.identity(), (first, ignored) -> first));
        List<DashboardResponse.ProviderUsage> providerUsage = events
                .countByModelAndStatus(ownerId, ChatRequestEvent.Status.COMPLETED).stream()
                .map(row -> {
                    String modelId = (String) row[0];
                    long count = ((Number) row[1]).longValue();
                    AiModelResponse model = catalog.get(modelId);
                    return new DashboardResponse.ProviderUsage(modelId,
                            model == null ? "Unknown provider" : model.provider(), count);
                }).toList();

        List<DashboardResponse.RequestActivity> recent = events
                .findTop10ByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
                .map(event -> {
                    AiModelResponse model = catalog.get(event.getModelId());
                    return new DashboardResponse.RequestActivity(event.getCreatedAt(), event.getModelId(),
                            model == null ? "Unknown provider" : model.provider(), event.getPrivacyMode(),
                            event.getPiiCount(), event.getStatus(), event.getErrorCode(), event.getErrorSummary());
                }).toList();

        PrivacySettings userSettings = settings.findByUser_Id(ownerId).orElse(null);
        PrivacyMode mode = userSettings == null ? PrivacyMode.STRICT : userSettings.getMode();
        boolean reviewBeforeSend = userSettings == null || userSettings.isReviewBeforeSend();
        return new DashboardResponse(completed + failed + processing, completed, failed, processing,
                conversations.countByUser_Id(ownerId), events.sumPiiCountByOwnerId(ownerId),
                mode, reviewBeforeSend, providerUsage, recent);
    }
}
