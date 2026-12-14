package com.promptshield.controller;

import com.promptshield.dto.ChatMessageResponse;
import com.promptshield.dto.ChatSummary;
import com.promptshield.dto.CreateChatRequest;
import com.promptshield.dto.RenameChatRequest;
import com.promptshield.dto.SendChatMessageRequest;
import com.promptshield.dto.SendChatMessageResponse;
import com.promptshield.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/chats")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping
    public List<ChatSummary> listChats(@AuthenticationPrincipal UserDetails principal) {
        return chatService.listChats(principal.getUsername());
    }

    @PostMapping
    public ResponseEntity<ChatSummary> createChat(@AuthenticationPrincipal UserDetails principal,
                                                   @Valid @RequestBody CreateChatRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chatService.createChat(principal.getUsername(), request));
    }

    @PatchMapping("/{id}")
    public ChatSummary renameChat(@AuthenticationPrincipal UserDetails principal,
                                  @PathVariable UUID id,
                                  @Valid @RequestBody RenameChatRequest request) {
        return chatService.renameChat(principal.getUsername(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteChat(@AuthenticationPrincipal UserDetails principal,
                                           @PathVariable UUID id) {
        chatService.deleteChat(principal.getUsername(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/messages")
    public List<ChatMessageResponse> listMessages(@AuthenticationPrincipal UserDetails principal,
                                                  @PathVariable UUID id) {
        return chatService.listMessages(principal.getUsername(), id);
    }

    @PostMapping("/{id}/messages")
    public SendChatMessageResponse sendMessage(@AuthenticationPrincipal UserDetails principal,
                                               @PathVariable UUID id,
                                               @Valid @RequestBody SendChatMessageRequest request) {
        return chatService.sendMessage(principal.getUsername(), id, request);
    }
}
