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
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static org.springframework.http.HttpStatus.GATEWAY_TIMEOUT;

@Service
public class GeminiProviderGateway implements ProviderClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiProviderGateway.class);

    private final RestClient client;
    private final String apiKey;
    private final String model;

    public GeminiProviderGateway(RestClient.Builder builder,
                                 @Value("${app.gemini.api-key:}") String apiKey,
                                 @Value("${app.gemini.api-base-url:https://generativelanguage.googleapis.com}") String baseUrl,
                                 @Value("${app.gemini.model:gemini-3.8-flash}") String model) {
        this.client = builder.clone().baseUrl(baseUrl).build();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
    }

    @Override
    public List<AiModelResponse> models() {
        return List.of(new AiModelResponse(model, "Gemini 3.8 Flash", "Google",
                "Google Gemini; configure GEMINI_API_KEY in the backend environment."));
    }

    @Override
    public boolean supports(String requestedModel) {
        return model.equals(requestedModel);
    }

    @Override
    public String generate(String sanitizedPrompt, String model) {
        if (!supports(model)) {
            throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Unsupported Gemini model.");
        }
        if (apiKey.isBlank()) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE,
                    "Gemini is not configured. Set GEMINI_API_KEY in the backend environment.");
        }
        if (apiKey.chars().anyMatch(Character::isWhitespace)) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE,
                    "GEMINI_API_KEY must contain only the key value. Re-enter it in the backend environment.");
        }

        Map<String, Object> request = Map.of("contents", List.of(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", sanitizedPrompt))
        )));

        try {
            JsonNode response = client.post()
                    .uri("/v1beta/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(JsonNode.class);
            String text = extractText(response);
            if (text.isBlank()) {
                throw new ResponseStatusException(BAD_GATEWAY,
                        "Gemini returned no text. The prompt may have been blocked by provider safety filters.");
            }
            return text;
        } catch (RestClientResponseException e) {
            // Log only status; provider bodies may contain private prompt or credential details.
            int status = e.getStatusCode().value();
            log.warn("Gemini provider returned HTTP status {}", status);
            String reason = switch (status) {
                case 400 -> "Gemini rejected the request. Check the configured model and request format.";
                case 401, 403 -> "Gemini rejected the API key or its access. Check GEMINI_API_KEY and Gemini API permissions.";
                case 404 -> "The configured Gemini model was not found. Check GEMINI_MODEL.";
                case 429 -> "Gemini quota or rate limit reached. Check the provider quota and try again later.";
                default -> "Gemini provider request failed (HTTP " + status + "). Try again later.";
            };
            throw new ResponseStatusException(BAD_GATEWAY, reason);
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(GATEWAY_TIMEOUT, "Gemini provider did not respond in time.");
        }
    }

    private static String extractText(JsonNode response) {
        if (response == null) return "";
        JsonNode parts = response.path("candidates").path(0).path("content").path("parts");
        if (!parts.isArray()) return "";
        StringBuilder text = new StringBuilder();
        for (JsonNode part : parts) {
            if (part.path("text").isTextual()) {
                if (!text.isEmpty()) text.append('\n');
                text.append(part.path("text").asText());
            }
        }
        return text.toString().trim();
    }
}
