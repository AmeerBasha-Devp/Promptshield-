package com.promptshield.service;

import com.promptshield.dto.AiModelResponse;

import java.util.List;

public interface AiProviderGateway {
    List<AiModelResponse> models();
    String generate(String sanitizedPrompt, String model);
}
