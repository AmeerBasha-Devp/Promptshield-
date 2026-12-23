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
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Runs the real security chain and JWT filter against an isolated in-memory test database. */
@SpringBootTest(properties = {
        "DB_URL=jdbc:h2:mem:promptshield-api;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "DB_USERNAME=sa",
        "DB_PASSWORD=test-only-password",
        "JWT_SECRET=VGhpc0lzQVNlY3VyZVRlc3RTZWNyZXRLZXlGb3JQcm9tcHRTaGllbGQxMjM=",
        "app.cors.allowed-origins=http://localhost:5173",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class PrivacyControllerTest {

    private static final String ENDPOINT = "/api/privacy/sanitize";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String bearerToken;

    @BeforeEach
    void registerTestUserAndGetToken() throws Exception {
        String email = "privacy-test-" + UUID.randomUUID() + "@example.com";
        String registration = """
                {"name":"Privacy Test","email":"%s","password":"TestPassword123"}
                """.formatted(email);

        MvcResult result = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registration))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        bearerToken = body.get("accessToken").asText();
    }

    @Test
    void rejectsRequestWithoutAuthentication() throws Exception {
        mvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"email a@example.com\",\"mode\":\"STRICT\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value(ENDPOINT));
    }

    @Test
    void rejectsInvalidBearerToken() throws Exception {
        mvc.perform(post(ENDPOINT)
                        .header("Authorization", "Bearer not-a-valid-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"email a@example.com\",\"mode\":\"STRICT\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void acceptsValidJwtAndReturnsSanitizedResponse() throws Exception {
        mvc.perform(post(ENDPOINT)
                        .header("Authorization", "Bearer " + bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"email a@example.com\",\"mode\":\"STRICT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sanitizedText").value("email [EMAIL_1]"))
                .andExpect(jsonPath("$.piiCount").value(1))
                .andExpect(jsonPath("$.detections[0].type").value("EMAIL"))
                .andExpect(jsonPath("$.detections[0].placeholder").value("[EMAIL_1]"));
    }

    @Test
    void apiMasksUnpromptedNameAddressLocationAndContextualIdentifiers() throws Exception {
        performAuthenticated("""
                        {"text":"Alex Morgan lives in London at 221B Baker Street. DOB: 04/12/1988. Passport number: X1234567.","mode":"STRICT"}
                        """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sanitizedText").value(
                        "[PERSON_1] lives in [LOCATION_1] at [ADDRESS_1]. DOB: [DATE_OF_BIRTH_1]. Passport number: [PASSPORT_1]."))
                .andExpect(jsonPath("$.piiCount").value(5))
                .andExpect(jsonPath("$.detections[?(@.type == 'PERSON')]", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.detections[?(@.type == 'LOCATION')]", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.detections[?(@.type == 'ADDRESS')]", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.detections[?(@.type == 'DATE_OF_BIRTH')]", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.detections[?(@.type == 'PASSPORT')]", org.hamcrest.Matchers.hasSize(1)));
    }

    @Test
    void privacySettingsRequireAuthentication() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/privacy/settings"))
                .andExpect(status().isUnauthorized());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/privacy/settings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"BALANCED\",\"reviewBeforeSend\":false}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void storesAndReloadsPrivacySettingsPerUser() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/privacy/settings")
                        .header("Authorization", "Bearer " + bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("STRICT"))
                .andExpect(jsonPath("$.reviewBeforeSend").value(true));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/privacy/settings")
                        .header("Authorization", "Bearer " + bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"BALANCED\",\"reviewBeforeSend\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("BALANCED"))
                .andExpect(jsonPath("$.reviewBeforeSend").value(false))
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/privacy/settings")
                        .header("Authorization", "Bearer " + bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("BALANCED"))
                .andExpect(jsonPath("$.reviewBeforeSend").value(false));
    }

    @Test
    void rejectsInvalidPrivacySettings() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/privacy/settings")
                        .header("Authorization", "Bearer " + bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"UNKNOWN\",\"reviewBeforeSend\":true}"))
                .andExpect(status().isBadRequest());

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/privacy/settings")
                        .header("Authorization", "Bearer " + bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"STRICT\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsBlankText() throws Exception {
        performAuthenticated("{\"text\":\"   \",\"mode\":\"STRICT\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.text").value("Text is required"));
    }

    @Test
    void rejectsTextLongerThan8000Characters() throws Exception {
        String text = "x".repeat(8001);
        String json = objectMapper.writeValueAsString(Map.of("text", text, "mode", "STRICT"));

        performAuthenticated(json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.text").value("Text must be 8000 characters or fewer"));
    }

    @Test
    void rejectsMissingMode() throws Exception {
        performAuthenticated("{\"text\":\"hello\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.mode").value("Privacy mode is required"));
    }

    @Test
    void rejectsUnknownModeAndMalformedJson() throws Exception {
        performAuthenticated("{\"text\":\"hello\",\"mode\":\"UNKNOWN\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"));

        performAuthenticated("{not-json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
    }

    private ResultActions performAuthenticated(String json) throws Exception {
        return mvc.perform(post(ENDPOINT)
                .header("Authorization", "Bearer " + bearerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }
}
