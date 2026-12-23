package com.promptshield.service;

import com.promptshield.entity.ChatRequestEvent;
import com.promptshield.privacy.PrivacyMode;
import com.promptshield.repository.ChatRequestEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ChatRequestMonitoringService {
    private final ChatRequestEventRepository events;

    public ChatRequestMonitoringService(ChatRequestEventRepository events) {
        this.events = events;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public UUID start(UUID ownerId, UUID conversationId, String modelId, PrivacyMode mode, int piiCount) {
        ChatRequestEvent event = new ChatRequestEvent(UUID.randomUUID(), ownerId, conversationId,
                modelId, mode, piiCount);
        events.saveAndFlush(event);
        return event.getId();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void complete(UUID eventId) {
        events.findById(eventId).ifPresent(event -> {
            event.complete();
            events.save(event);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void fail(UUID eventId, int statusCode) {
        events.findById(eventId).ifPresent(event -> {
            event.fail(statusCode);
            events.save(event);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deleteForConversation(UUID conversationId) {
        events.deleteByConversationId(conversationId);
    }
}
