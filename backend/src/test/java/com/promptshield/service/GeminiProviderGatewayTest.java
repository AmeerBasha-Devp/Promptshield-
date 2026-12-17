package com.promptshield.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.POST;

class GeminiProviderGatewayTest {

    @Test
    void sendsSanitizedPromptUsingApiKeyHeaderAndParsesGeminiText() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiProviderGateway gateway = new GeminiProviderGateway(builder, "test-key",
                "https://generativelanguage.googleapis.com", "gemini-3.8-flash");
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"))
                .andExpect(method(POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {"contents":[{"role":"user","parts":[{"text":"My name is [PERSON_1]. My ATM PIN is [PIN_1]. Email [EMAIL_1]."}]}]}
                        """))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"Hello from Gemini"}]}}]}
                        """, MediaType.APPLICATION_JSON));

        assertEquals("Hello from Gemini", gateway.generate(
                "My name is [PERSON_1]. My ATM PIN is [PIN_1]. Email [EMAIL_1].", "gemini-3.8-flash"));
        server.verify();
    }

    @Test
    void reportsMissingKeyWithoutMakingProviderRequest() {
        GeminiProviderGateway gateway = new GeminiProviderGateway(RestClient.builder(), " ",
                "https://generativelanguage.googleapis.com", "gemini-3.8-flash");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> gateway.generate("safe prompt", "gemini-3.8-flash"));

        assertEquals(SERVICE_UNAVAILABLE, error.getStatusCode());
    }

    @Test
    void rejectsMultilineConfigurationInsteadOfSendingItAsAHeader() {
        GeminiProviderGateway gateway = new GeminiProviderGateway(RestClient.builder(),
                "$env:GEMINI_API_KEY = command text\nSet-Clipboard -Value \"\"",
                "https://generativelanguage.googleapis.com", "gemini-3.8-flash");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> gateway.generate("safe prompt", "gemini-3.8-flash"));

        assertEquals(SERVICE_UNAVAILABLE, error.getStatusCode());
        org.junit.jupiter.api.Assertions.assertTrue(error.getReason().contains("only the key value"));
    }

    @Test
    void hidesProviderErrorBodyFromApiError() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiProviderGateway gateway = new GeminiProviderGateway(builder, "test-key",
                "https://generativelanguage.googleapis.com", "gemini-3.8-flash");
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"))
                .andRespond(withServerError().body("private provider detail"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> gateway.generate("safe prompt", "gemini-3.8-flash"));

        assertEquals(BAD_GATEWAY, error.getStatusCode());
        org.junit.jupiter.api.Assertions.assertFalse(error.getReason().contains("private provider detail"));
        server.verify();
    }
}
