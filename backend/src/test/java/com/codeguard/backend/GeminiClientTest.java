
package com.codeguard.backend;

import com.codeguard.backend.config.GeminiConfig.GeminiConfiguration;
import com.codeguard.backend.service.GeminiClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import org.springframework.http.HttpStatus;




class GeminiClientTest {

    @Test
    void shouldExtractGeneratedTextFromResponse() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        GeminiClient client = new GeminiClient(
                new GeminiConfiguration("test-key"),
                builder,
                new ObjectMapper()
        );

        server.expect(requestTo(
                        "https://generativelanguage.googleapis.com/v1beta/interactions"))
                .andExpect(method(POST))
                .andRespond(withSuccess("""
                        {
                          "steps": [
                            {
                              "type": "model_output",
                              "content": [
                                {
                                  "type": "text",
                                  "text": "CodeGuard test successful"
                                }
                              ]
                            }
                          ]
                        }
                        """, APPLICATION_JSON));

        String result = client.generateText("Test prompt");

        assertEquals("CodeGuard test successful", result);
        server.verify();
    }

    @Test
    void shouldRejectAnEmptyPrompt() {
        GeminiClient client = new GeminiClient(
                new GeminiConfiguration("test-key"),
                RestClient.builder(),
                new ObjectMapper()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> client.generateText(" ")
        );
    }
    
@Test
void shouldHandleHttpErrorsWithoutExposingProviderResponse() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server =
            MockRestServiceServer.bindTo(builder).build();

    GeminiClient client = new GeminiClient(
            new GeminiConfiguration("test-key"),
            builder,
            new ObjectMapper()
    );

    server.expect(requestTo(
                    "https://generativelanguage.googleapis.com/v1beta/interactions"))
            .andExpect(method(POST))
            .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                    .contentType(APPLICATION_JSON)
                    .body("""
                            {
                              "error": {
                                "message": "Sensitive provider diagnostic"
                              }
                            }
                            """));

    IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> client.generateText("Test prompt")
    );

    assertEquals(
            "Gemini API request failed with HTTP status 401.",
            exception.getMessage()
    );

    assertTrue(
            !exception.getMessage().contains("Sensitive provider diagnostic")
    );

    server.verify();
}

}
