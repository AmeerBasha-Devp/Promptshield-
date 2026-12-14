package com.promptshield.service;

import com.promptshield.dto.AiModelResponse;
import com.promptshield.dto.ChatMessageResponse;
import com.promptshield.dto.ChatSummary;
import com.promptshield.dto.CreateChatRequest;
import com.promptshield.dto.RenameChatRequest;
import com.promptshield.dto.SendChatMessageRequest;
import com.promptshield.dto.SendChatMessageResponse;
import com.promptshield.entity.ChatConversation;
import com.promptshield.entity.ChatMessage;
import com.promptshield.entity.User;
import com.promptshield.privacy.PrivacyMode;
import com.promptshield.privacy.PrivacySanitizeResponse;
import com.promptshield.privacy.PrivacySanitizationService;
import com.promptshield.repository.ChatConversationRepository;
import com.promptshield.repository.ChatMessageRepository;
import com.promptshield.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ChatService {

    private static final String NEW_CHAT_TITLE = "New chat";
    private static final Pattern PLACEHOLDER = Pattern.compile(
            "\\[(?:API_KEY|CARD|SSN|PIN|EMAIL|PHONE|IP_ADDRESS|PERSON)_\\d+\\]");
    private static final List<AiModelResponse> MODELS = List.of(
            new AiModelResponse("gpt-4o", "GPT-4o", "OpenAI",
                    "Demo reply only; live provider integration is not configured."),
            new AiModelResponse("claude-sonnet", "Claude Sonnet", "Anthropic",
                    "Demo reply only; live provider integration is not configured."),
            new AiModelResponse("gemini-pro", "Gemini Pro", "Google",
                    "Demo reply only; live provider integration is not configured.")
    );

    private final ChatConversationRepository conversations;
    private final ChatMessageRepository messages;
    private final UserRepository users;
    private final PrivacySanitizationService sanitization;

    public ChatService(ChatConversationRepository conversations, ChatMessageRepository messages,
                       UserRepository users, PrivacySanitizationService sanitization) {
        this.conversations = conversations;
        this.messages = messages;
        this.users = users;
        this.sanitization = sanitization;
    }

    public List<AiModelResponse> listModels() {
        return MODELS;
    }

    @Transactional(readOnly = true)
    public List<ChatSummary> listChats(String email) {
        User owner = requireUser(email);
        return conversations.findAllByUserOrderByUpdatedAtDesc(owner).stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional
    public ChatSummary createChat(String email, CreateChatRequest request) {
        requireModel(request.model());
        User owner = requireUser(email);
        String title = request.title() == null || request.title().isBlank()
                ? NEW_CHAT_TITLE : request.title().trim();
        ChatConversation conversation = conversations.save(
                new ChatConversation(owner, title, request.model()));
        return toSummary(conversation);
    }

    @Transactional
    public ChatSummary renameChat(String email, UUID chatId, RenameChatRequest request) {
        ChatConversation conversation = requireConversation(email, chatId);
        conversation.setTitle(request.title().trim());
        conversation.touch();
        return toSummary(conversation);
    }

    @Transactional
    public void deleteChat(String email, UUID chatId) {
        conversations.delete(requireConversation(email, chatId));
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> listMessages(String email, UUID chatId) {
        requireConversation(email, chatId);
        return messages.findAllByConversationIdOrderByCreatedAtAsc(chatId).stream()
                .map(this::toMessage)
                .toList();
    }

    @Transactional
    public SendChatMessageResponse sendMessage(String email, UUID chatId, SendChatMessageRequest request) {
        requireModel(request.model());
        ChatConversation conversation = requireConversation(email, chatId);

        // Treat client sanitization as a preview only. Always sanitize again on the server.
        PrivacySanitizeResponse result = sanitization.sanitize(request.content(), request.privacyMode());
        String safeContent = result.sanitizedText();
        int piiCount = request.privacyMode() == PrivacyMode.OFF
                ? 0 : Math.max(result.piiCount(), countPlaceholders(safeContent));

        ChatMessage userMessage = messages.save(new ChatMessage(
                conversation, "user", safeContent, null, request.privacyMode(), piiCount));

        // Provider integrations are a later module. Keep this response explicit and local.
        String reply = demoReply(safeContent);
        ChatMessage assistantMessage = messages.save(new ChatMessage(
                conversation, "assistant", reply, request.model(), null, null));

        if (NEW_CHAT_TITLE.equals(conversation.getTitle())) {
            conversation.setTitle(toTitle(safeContent));
        }
        conversation.setModel(request.model());
        conversation.touch();
        conversations.save(conversation);

        return new SendChatMessageResponse(
                toMessage(userMessage), toMessage(assistantMessage), toSummary(conversation));
    }

    private User requireUser(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User session is invalid"));
    }

    private ChatConversation requireConversation(String email, UUID id) {
        User owner = requireUser(email);
        return conversations.findByIdAndUser(id, owner)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chat not found"));
    }

    private static void requireModel(String model) {
        if (model == null || MODELS.stream().noneMatch(available -> available.id().equals(model))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported model");
        }
    }

    private static int countPlaceholders(String text) {
        Matcher matcher = PLACEHOLDER.matcher(text);
        int count = 0;
        while (matcher.find()) count++;
        return count;
    }

    private static String toTitle(String text) {
        String oneLine = text.replaceAll("\\s+", " ").trim();
        if (oneLine.isEmpty()) return NEW_CHAT_TITLE;
        return oneLine.substring(0, Math.min(oneLine.length(), 120));
    }

    private static String demoReply(String content) {
        String excerpt = content.length() > 280 ? content.substring(0, 280) + "…" : content;
        return "PromptShield received and stored this message locally. Live AI provider integration " +
                "is not configured yet.\n\nSanitized prompt:\n\n> " + excerpt;
    }

    private ChatSummary toSummary(ChatConversation conversation) {
        return new ChatSummary(conversation.getId(), conversation.getTitle(),
                conversation.getModel(), conversation.getUpdatedAt());
    }

    private ChatMessageResponse toMessage(ChatMessage message) {
        ChatMessageResponse.PrivacyDetails privacy = message.getPrivacyMode() == null
                ? null
                : new ChatMessageResponse.PrivacyDetails(message.getPrivacyMode(), message.getPiiCount());
        return new ChatMessageResponse(message.getId(), message.getRole(), message.getContent(),
                message.getCreatedAt(), message.getModel(), privacy);
    }
}
