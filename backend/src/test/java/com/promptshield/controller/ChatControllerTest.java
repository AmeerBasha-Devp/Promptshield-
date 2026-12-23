package com.promptshield.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.promptshield.dto.AiModelResponse;
import com.promptshield.service.AiProviderGateway;
import com.promptshield.repository.EncryptedPiiMappingRepository;
import com.promptshield.repository.UserRepository;
import org.springframework.boot.test.context.TestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "DB_URL=jdbc:h2:mem:promptshield-api;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "DB_USERNAME=sa",
        "DB_PASSWORD=test-only-password",
        "JWT_SECRET=VGhpc0lzQVNlY3VyZVRlc3RTZWNyZXRLZXlGb3JQcm9tcHRTaGllbGQxMjM=",
        "PII_ENCRYPTION_KEY=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.cors.allowed-origins=http://localhost:5173",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@Import(ChatControllerTest.FakeProviderConfiguration.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private FakeAiProviderGateway fakeAiProviderGateway;

    @Autowired
    private EncryptedPiiMappingRepository piiMappings;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String userToken;

    @BeforeEach
    void registerUser() throws Exception {
        userToken = registerAndGetToken("chat-test-" + UUID.randomUUID() + "@example.com");
    }

    @Test
    void modelCatalogRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/models"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/models").header("Authorization", bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$..id", org.hamcrest.Matchers.hasItem("gemini-3.8-flash")))
                .andExpect(jsonPath("$..provider", org.hamcrest.Matchers.hasItem("Anthropic")));
    }

    @Test
    void dashboardRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
    }

    @Test
    void ignoresRequestedAdminRoleAndPersistsBCryptHash() throws Exception {
        String email = "role-test-" + UUID.randomUUID() + "@example.test";
        String password = "RoleCheckSecret123";
        String request = """
                {"name":"Role Test","email":"%s","password":"%s","role":"ADMIN"}
                """.formatted(email, password);

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("USER"));

        var saved = users.findByEmail(email).orElseThrow();
        org.junit.jupiter.api.Assertions.assertNotEquals(password, saved.getPasswordHash());
        org.junit.jupiter.api.Assertions.assertTrue(saved.getPasswordHash().matches("^\\$2[aby]\\$\\d{2}\\$.*"));
        org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches(password, saved.getPasswordHash()));
    }

    @Test
    void createsListsRenamesAndDeletesConversation() throws Exception {
        UUID id = createChat(userToken);

        mvc.perform(get("/api/chats").header("Authorization", bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()))
                .andExpect(jsonPath("$[0].title").value("New chat"));

        mvc.perform(patch("/api/chats/{id}", id)
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Renamed chat\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Renamed chat"));

        mvc.perform(delete("/api/chats/{id}", id)
                        .header("Authorization", bearer(userToken)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/chats/{id}/messages", id)
                        .header("Authorization", bearer(userToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void sanitizesAndPersistsMessagesAndReturnsProviderReply() throws Exception {
        UUID chatId = createChat(userToken);
        String sendRequest = """
                {"content":"My name is Alex Morgan. My ATM PIN is 7319. Email alex.morgan@example.test. Home: 221B Baker Street. DOB: 04/12/1988.", "model":"gemini-3.8-flash", "privacyMode":"STRICT", "reviewed":true}
                """;

        mvc.perform(post("/api/chats/{id}/messages", chatId)
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sendRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userMessage.content").value(
                        "My name is [PERSON_1]. My ATM PIN is [PIN_1]. Email [EMAIL_1]. Home: [ADDRESS_1]. DOB: [DATE_OF_BIRTH_1]."))
                .andExpect(jsonPath("$.userMessage.privacy.mode").value("STRICT"))
                .andExpect(jsonPath("$.userMessage.privacy.piiCount").value(5))
                .andExpect(jsonPath("$.assistantMessage.content").value("Fake Gemini response"));

        org.junit.jupiter.api.Assertions.assertEquals(
                "My name is [PERSON_1]. My ATM PIN is [PIN_1]. Email [EMAIL_1]. Home: [ADDRESS_1]. DOB: [DATE_OF_BIRTH_1].",
                fakeAiProviderGateway.lastPrompt.get());
        org.junit.jupiter.api.Assertions.assertEquals(1, piiMappings.count());
        var encryptedMapping = piiMappings.findAll().get(0);
        org.junit.jupiter.api.Assertions.assertFalse(encryptedMapping.getCiphertextBase64().contains("Alex Morgan"));
        org.junit.jupiter.api.Assertions.assertFalse(encryptedMapping.getCiphertextBase64().contains("7319"));
        org.junit.jupiter.api.Assertions.assertFalse(encryptedMapping.getCiphertextBase64().contains("alex.morgan@example.test"));
        org.junit.jupiter.api.Assertions.assertFalse(encryptedMapping.getCiphertextBase64().contains("221B Baker Street"));
        org.junit.jupiter.api.Assertions.assertFalse(encryptedMapping.getCiphertextBase64().contains("04/12/1988"));

        mvc.perform(get("/api/chats/{id}/messages", chatId)
                        .header("Authorization", bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].content").value(
                        "My name is [PERSON_1]. My ATM PIN is [PIN_1]. Email [EMAIL_1]. Home: [ADDRESS_1]. DOB: [DATE_OF_BIRTH_1]."))
                .andExpect(jsonPath("$[0].content", org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Alex Morgan"))))
                .andExpect(jsonPath("$[0].content", org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("7319"))))
                .andExpect(jsonPath("$[0].content", org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("alex.morgan@example.test"))));

        mvc.perform(get("/api/dashboard").header("Authorization", bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRequests").value(1))
                .andExpect(jsonPath("$.completedRequests").value(1))
                .andExpect(jsonPath("$.failedRequests").value(0))
                .andExpect(jsonPath("$.conversations").value(1))
                .andExpect(jsonPath("$.detectedEntities").value(5))
                .andExpect(jsonPath("$.privacyMode").value("STRICT"))
                .andExpect(jsonPath("$.providerUsage[0].modelId").value("gemini-3.8-flash"))
                .andExpect(jsonPath("$.providerUsage[0].requests").value(1))
                .andExpect(jsonPath("$.recentRequests[0].status").value("COMPLETED"));
    }

    @Test
    void dashboardRetainsSafeFailedProviderRequestStatus() throws Exception {
        UUID chatId = createChat(userToken);
        fakeAiProviderGateway.failNext.set(true);

        mvc.perform(post("/api/chats/{id}/messages", chatId)
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Hello\",\"model\":\"gemini-3.8-flash\",\"privacyMode\":\"STRICT\",\"reviewed\":false}"))
                .andExpect(status().isBadGateway());

        mvc.perform(get("/api/dashboard").header("Authorization", bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRequests").value(1))
                .andExpect(jsonPath("$.completedRequests").value(0))
                .andExpect(jsonPath("$.failedRequests").value(1))
                .andExpect(jsonPath("$.recentRequests[0].status").value("FAILED"))
                .andExpect(jsonPath("$.recentRequests[0].errorCode").value("HTTP_502"))
                .andExpect(jsonPath("$.recentRequests[0].errorSummary").value("Provider request failed."));
    }

    @Test
    void preventsAUserFromReadingAnotherUsersConversation() throws Exception {
        UUID chatId = createChat(userToken);
        String otherToken = registerAndGetToken("other-" + UUID.randomUUID() + "@example.com");

        mvc.perform(get("/api/chats/{id}/messages", chatId)
                        .header("Authorization", bearer(otherToken)))
                .andExpect(status().isNotFound());

        mvc.perform(delete("/api/chats/{id}", chatId)
                        .header("Authorization", bearer(otherToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsUnsupportedModelsAndInvalidMessageBodies() throws Exception {
        mvc.perform(post("/api/chats")
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"model\":\"not-a-model\"}"))
                .andExpect(status().isBadRequest());

        UUID chatId = createChat(userToken);
        mvc.perform(post("/api/chats/{id}/messages", chatId)
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "content", " ", "model", "gemini-3.8-flash", "privacyMode", "STRICT"))))
                .andExpect(status().isBadRequest());
    }

    private UUID createChat(String token) throws Exception {
        MvcResult result = mvc.perform(post("/api/chats")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"model\":\"gemini-3.8-flash\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(body.get("id").asText());
    }

    private String registerAndGetToken(String email) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "name", "Chat Test", "email", email, "password", "TestPassword123"));
        MvcResult result = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    @TestConfiguration
    static class FakeProviderConfiguration {
        @Bean
        @Primary
        FakeAiProviderGateway fakeAiProviderGateway() {
            return new FakeAiProviderGateway();
        }
    }

    static class FakeAiProviderGateway implements AiProviderGateway {
        private final AtomicReference<String> lastPrompt = new AtomicReference<>();
        private final AtomicBoolean failNext = new AtomicBoolean();

        @Override
        public List<AiModelResponse> models() {
            return List.of(
                    new AiModelResponse("gemini-3.8-flash", "Gemini", "Google", "Test provider"),
                    new AiModelResponse("gpt-6.3-astra", "GPT", "OpenAI", "Test provider"),
                    new AiModelResponse("claude-sonnet-5", "Claude", "Anthropic", "Test provider"),
                    new AiModelResponse("muse-spark-1.3", "Muse Spark", "Meta", "Test provider"),
                    new AiModelResponse("grok-4.6", "Grok", "xAI", "Test provider")
            );
        }

        @Override
        public String generate(String sanitizedPrompt, String model) {
            lastPrompt.set(sanitizedPrompt);
            if (failNext.getAndSet(false)) {
                throw new org.springframework.web.server.ResponseStatusException(
                        HttpStatus.BAD_GATEWAY, "Fake provider failure including secret-like details");
            }
            return "Fake Gemini response";
        }
    }
}
