
package com.codeguard.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import com.fasterxml.jackson.databind.ObjectMapper;

@Configuration
public class GeminiConfig {
    @Bean
        public ObjectMapper objectMapper() {
            return new ObjectMapper();
        }

    @Bean
        public RestClient.Builder restClientBuilder() {
            return RestClient.builder();
        }

    @Bean
    public GeminiConfiguration geminiConfiguration(
            @Value("${gemini.api.key}") String apiKey) {

        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException(
                    "Gemini API key is missing. Check GEMINI_API_KEY."
            );
        }

        return new GeminiConfiguration(apiKey);
    }

    public record GeminiConfiguration(String apiKey) {
        public boolean isConfigured() {
            return StringUtils.hasText(apiKey);
        }
    }
}
