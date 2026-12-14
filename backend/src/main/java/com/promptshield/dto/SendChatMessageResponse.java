package com.promptshield.dto;

public record SendChatMessageResponse(
        ChatMessageResponse userMessage,
        ChatMessageResponse assistantMessage,
        ChatSummary chat
) {
}
