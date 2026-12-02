
package com.codeguard.backend.service;

import com.codeguard.backend.config.GeminiConfig.GeminiConfiguration;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

@Service
public class GeminiClient {

    private static final String API_URL =
            "https://generativelanguage.googleapis.com/v1beta/interactions";

    private static final String MODEL = "gemini-3.8-flash";

    private final GeminiConfiguration configuration;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public GeminiClient(
            GeminiConfiguration configuration,
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper) {

        this.configuration = configuration;
        
        this.restClient = restClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    public String generateText(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException(
                    "Prompt must not be empty."
            );
        }

        Map<String, Object> requestBody = Map.of(
                "model", MODEL,
                "input", prompt
        );

        try {
            String response = restClient.post()
                    .uri(API_URL)
                    .header(
                            "x-goog-api-key",
                            configuration.apiKey()
                    )
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            if (response == null || response.isBlank()) {
                throw new IllegalStateException(
                        "Gemini returned an empty response."
                );
            }

            JsonNode root = objectMapper.readTree(response);
            JsonNode steps = root.path("steps");

            for (int i = steps.size() - 1; i >= 0; i--) {
                JsonNode step = steps.get(i);

                if (!"model_output".equals(
                        step.path("type").asText())) {
                    continue;
                }

                JsonNode content = step.path("content");

                for (JsonNode item : content) {
                    if ("text".equals(
                            item.path("type").asText())) {
                        String text = item.path("text").asText();

                        if (!text.isBlank()) {
                            return text;
                        }
                    }
                }
            }

            throw new IllegalStateException(
                    "Gemini response did not contain generated text."
            );

        } catch (RestClientResponseException exception) {
            // Do not expose the API key or raw provider response.
            throw new IllegalStateException(
                    "Gemini API request failed with HTTP status "
                            + exception.getStatusCode().value() + ".",
                    exception
            );
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to process the Gemini API response.",
                    exception
            );
        }
    }
}
