package com.promptshield.controller;

import com.promptshield.dto.AiModelResponse;
import com.promptshield.service.ChatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/models")
public class ModelController {

    private final ChatService chatService;

    public ModelController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping
    public List<AiModelResponse> listModels() {
        // SecurityConfig requires a valid session for model selection.
        return chatService.listModels();
    }
}
