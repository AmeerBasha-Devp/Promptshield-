package com.promptshield.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.promptshield.dto.AiModelResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.GATEWAY_TIMEOUT;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

/** OpenAI Responses, Anthropic Messages, Meta Chat Completions and xAI Responses clients. */
@Service
public class AdditionalProviderClient implements ProviderClient {

    private static final Logger log = LoggerFactory.getLogger(AdditionalProviderClient.class);
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private final List<Target> targets;
    private final RestClient.Builder builder;

    public AdditionalProviderClient(
            RestClient.Builder builder,
            @Value("${app.providers.openai.api-key:}") String openAiKey,
            @Value("${app.providers.openai.model:gpt-6.3-astra}") String openAiModel,
            @Value("${app.providers.openai.api-base-url:https://api.openai.com}") String openAiBaseUrl,
            @Value("${app.providers.anthropic.api-key:}") String anthropicKey,
            @Value("${app.providers.anthropic.model:claude-sonnet-5}") String anthropicModel,
            @Value("${app.providers.anthropic.api-base-url:https://api.anthropic.com}") String anthropicBaseUrl,
            @Value("${app.providers.meta.api-key:}") String metaKey,
            @Value("${app.providers.meta.model:muse-spark-1.3}") String metaModel,
            @Value("${app.providers.meta.api-base-url:https://api.meta.ai}") String metaBaseUrl,
            @Value("${app.providers.xai.api-key:}") String xaiKey,
            @Value("${app.providers.xai.model:grok-4.6}") String xaiModel,
            @Value("${app.providers.xai.api-base-url:https://api.x.ai}") String xaiBaseUrl) {
        this.builder = builder;
        this.targets = List.of(
                new Target(openAiModel, "GPT", "OpenAI", openAiBaseUrl, openAiKey, "OPENAI_API_KEY", Protocol.RESPONSES),
                new Target(anthropicModel, "Claude Sonnet", "Anthropic", anthropicBaseUrl, anthropicKey,
                        "ANTHROPIC_API_KEY", Protocol.ANTHROPIC_MESSAGES),
                new Target(metaModel, "Muse Spark", "Meta", metaBaseUrl, metaKey, "MODEL_API_KEY", Protocol.CHAT_COMPLETIONS),
                new Target(xaiModel, "Grok", "xAI", xaiBaseUrl, xaiKey, "XAI_API_KEY", Protocol.RESPONSES)
        );
    }

    @Override
    public List<AiModelResponse> models() {
        return targets.stream().map(Target::toModel).toList();
    }

    @Override
    public boolean supports(String model) {
        return targets.stream().anyMatch(target -> target.modelId.equals(model));
    }

    @Override
    public String generate(String sanitizedPrompt, String model) {
        Target target = targets.stream().filter(candidate -> candidate.modelId.equals(model)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,
                        "Unsupported model"));
        String key = target.apiKey == null ? "" : target.apiKey.trim();
        if (key.isBlank() || key.chars().anyMatch(Character::isWhitespace)) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE,
                    target.environmentVariable + " is not configured as a single API key value.");
        }

        RestClient client = builder.clone().baseUrl(target.baseUrl).build();
        try {
            RestClient.RequestBodySpec request = client.post()
                    .uri(target.protocol.path)
                    .contentType(MediaType.APPLICATION_JSON);
            if (target.protocol == Protocol.ANTHROPIC_MESSAGES) {
                request.header("x-api-key", key).header("anthropic-version", ANTHROPIC_VERSION);
            } else {
                request.header("Authorization", "Bearer " + key);
            }
            JsonNode response = request.body(target.protocol.request(target.modelId, sanitizedPrompt))
                    .retrieve().body(JsonNode.class);
            String text = target.protocol.extractText(response);
            if (text.isBlank()) {
                throw new ResponseStatusException(BAD_GATEWAY, target.provider + " returned no text.");
            }
            return text;
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            log.warn("{} provider returned HTTP status {}", target.provider, status);
            String message = switch (status) {
                case 401, 403 -> target.provider + " rejected the API key or its access. Check the provider key and API permissions.";
                case 404 -> target.provider + " model or endpoint was not found. Check the configured model.";
                case 429 -> target.provider + " quota or rate limit reached. Try again later.";
                default -> target.provider + " provider request failed (HTTP " + status + ").";
            };
            throw new ResponseStatusException(BAD_GATEWAY, message);
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(GATEWAY_TIMEOUT, target.provider + " provider did not respond in time.");
        }
    }

    private record Target(String modelId, String name, String provider, String baseUrl,
                          String apiKey, String environmentVariable, Protocol protocol) {
        AiModelResponse toModel() {
            return new AiModelResponse(modelId, name, provider,
                    "Server-side provider integration; configure " + environmentVariable + " in the backend environment.");
        }
    }

    private enum Protocol {
        RESPONSES("/v1/responses") {
            @Override Object request(String model, String prompt) {
                return Map.of("model", model, "input", prompt);
            }
            @Override String extractText(JsonNode response) {
                StringBuilder output = new StringBuilder();
                JsonNode items = response == null ? null : response.path("output");
                if (items != null && items.isArray()) {
                    for (JsonNode item : items) {
                        JsonNode content = item.path("content");
                        if (content.isArray()) {
                            for (JsonNode part : content) appendText(output, part.path("text"));
                        }
                    }
                }
                return output.toString().trim();
            }
        },
        ANTHROPIC_MESSAGES("/v1/messages") {
            @Override Object request(String model, String prompt) {
                return Map.of("model", model, "max_tokens", 1024,
                        "messages", List.of(Map.of("role", "user", "content", prompt)));
            }
            @Override String extractText(JsonNode response) {
                return extractContentParts(response == null ? null : response.path("content"));
            }
        },
        CHAT_COMPLETIONS("/v1/chat/completions") {
            @Override Object request(String model, String prompt) {
                return Map.of("model", model,
                        "messages", List.of(Map.of("role", "user", "content", prompt)));
            }
            @Override String extractText(JsonNode response) {
                JsonNode content = response == null ? null : response.path("choices").path(0).path("message").path("content");
                return content != null && content.isTextual() ? content.asText().trim() : extractContentParts(content);
            }
        };

        private final String path;
        Protocol(String path) { this.path = path; }
        abstract Object request(String model, String prompt);
        abstract String extractText(JsonNode response);

        private static String extractContentParts(JsonNode parts) {
            if (parts == null || !parts.isArray()) return "";
            StringBuilder output = new StringBuilder();
            for (JsonNode part : parts) appendText(output, part.path("text"));
            return output.toString().trim();
        }

        private static void appendText(StringBuilder output, JsonNode text) {
            if (text != null && text.isTextual()) {
                if (!output.isEmpty()) output.append('\n');
                output.append(text.asText());
            }
        }
    }
}
