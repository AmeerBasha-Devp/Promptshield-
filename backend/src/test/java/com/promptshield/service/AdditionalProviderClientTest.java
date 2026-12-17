package com.promptshield.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AdditionalProviderClientTest {

    private static final String BASE = "https://provider.test";

    @Test
    void callsEachProviderProtocolAndExtractsItsText() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AdditionalProviderClient client = client(builder, "openai-key", "anthropic-key", "meta-key", "xai-key");

        server.expect(requestTo(BASE + "/v1/responses"))
                .andExpect(method(POST))
                .andExpect(header("Authorization", "Bearer openai-key"))
                .andExpect(content().json("""
                        {"model":"gpt-6.3-astra","input":"Masked [EMAIL_1]"}
                        """))
                .andRespond(withSuccess("""
                        {"output":[{"type":"message","content":[{"type":"output_text","text":"OpenAI reply"}]}]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/v1/messages"))
                .andExpect(method(POST))
                .andExpect(header("x-api-key", "anthropic-key"))
                .andExpect(header("anthropic-version", "2023-06-01"))
                .andRespond(withSuccess("""
                        {"content":[{"type":"text","text":"Claude reply"}]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/v1/chat/completions"))
                .andExpect(method(POST))
                .andExpect(header("Authorization", "Bearer meta-key"))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"content":"Meta reply"}}]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/v1/responses"))
                .andExpect(method(POST))
                .andExpect(header("Authorization", "Bearer xai-key"))
                .andRespond(withSuccess("""
                        {"output":[{"type":"message","content":[{"type":"output_text","text":"Grok reply"}]}]}
                        """, MediaType.APPLICATION_JSON));

        assertEquals("OpenAI reply", client.generate("Masked [EMAIL_1]", "gpt-6.3-astra"));
        assertEquals("Claude reply", client.generate("Masked [EMAIL_1]", "claude-sonnet-5"));
        assertEquals("Meta reply", client.generate("Masked [EMAIL_1]", "muse-spark-1.3"));
        assertEquals("Grok reply", client.generate("Masked [EMAIL_1]", "grok-4.6"));
        server.verify();
    }

    @Test
    void reportsMissingProviderKeyWithoutSendingRequest() {
        AdditionalProviderClient client = client(RestClient.builder(), "", "", "", "");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> client.generate("safe prompt", "gpt-6.3-astra"));

        assertEquals(SERVICE_UNAVAILABLE, error.getStatusCode());
    }

    private static AdditionalProviderClient client(RestClient.Builder builder,
                                                   String openAiKey, String anthropicKey,
                                                   String metaKey, String xaiKey) {
        return new AdditionalProviderClient(builder,
                openAiKey, "gpt-6.3-astra", BASE,
                anthropicKey, "claude-sonnet-5", BASE,
                metaKey, "muse-spark-1.3", BASE,
                xaiKey, "grok-4.6", BASE);
    }
}
