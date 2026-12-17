package com.promptshield.service;

import com.promptshield.dto.AiModelResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DefaultAiProviderGateway implements AiProviderGateway {

    private final List<ProviderClient> providers;

    public DefaultAiProviderGateway(List<ProviderClient> providers) {
        this.providers = List.copyOf(providers);
    }

    @Override
    public List<AiModelResponse> models() {
        return providers.stream().flatMap(provider -> provider.models().stream()).toList();
    }

    @Override
    public String generate(String sanitizedPrompt, String model) {
        return providers.stream().filter(provider -> provider.supports(model)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported model"))
                .generate(sanitizedPrompt, model);
    }
}
