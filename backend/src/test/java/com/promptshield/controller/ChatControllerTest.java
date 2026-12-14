package com.promptshield.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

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
        "app.cors.allowed-origins=http://localhost:5173",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ChatControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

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
                .andExpect(jsonPath("$[0].id").value("gpt-4o"))
                .andExpect(jsonPath("$[0].description").value(
                        "Demo reply only; live provider integration is not configured."));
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
    void sanitizesAndPersistsMessagesAndReturnsExplicitDemoReply() throws Exception {
        UUID chatId = createChat(userToken);
        String sendRequest = """
                {"content":"Contact alex@example.com or call 9876543210", "model":"gpt-4o", "privacyMode":"STRICT", "reviewed":true}
                """;

        mvc.perform(post("/api/chats/{id}/messages", chatId)
                        .header("Authorization", bearer(userToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sendRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userMessage.content").value("Contact [EMAIL_1] or call [PHONE_1]"))
                .andExpect(jsonPath("$.userMessage.privacy.mode").value("STRICT"))
                .andExpect(jsonPath("$.userMessage.privacy.piiCount").value(2))
                .andExpect(jsonPath("$.assistantMessage.content").value(org.hamcrest.Matchers.containsString(
                        "Live AI provider integration is not configured yet")));

        mvc.perform(get("/api/chats/{id}/messages", chatId)
                        .header("Authorization", bearer(userToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].content").value("Contact [EMAIL_1] or call [PHONE_1]"))
                .andExpect(jsonPath("$[0].content", org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("alex@example.com"))));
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
                                "content", " ", "model", "gpt-4o", "privacyMode", "STRICT"))))
                .andExpect(status().isBadRequest());
    }

    private UUID createChat(String token) throws Exception {
        MvcResult result = mvc.perform(post("/api/chats")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"model\":\"gpt-4o\"}"))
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
}
