package com.promptshield.service;

import com.promptshield.dto.AiModelResponse;

import java.util.List;

interface ProviderClient {
    List<AiModelResponse> models();
    boolean supports(String model);
    String generate(String sanitizedPrompt, String model);
}
