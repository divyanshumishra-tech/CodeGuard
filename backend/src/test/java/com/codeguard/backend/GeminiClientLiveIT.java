
package com.codeguard.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.codeguard.backend.service.GeminiClient;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest
class GeminiClientLiveIT {

    @Autowired
    private GeminiClient geminiClient;

    @Test
    void shouldGenerateTextUsingGemini() {
        String response = geminiClient.generateText(
                "Reply with exactly these words: CodeGuard Gemini test successful"
        );

        assertNotNull(response, "Gemini response must not be null");
        assertFalse(response.isBlank(), "Gemini response must not be blank");

        System.out.println("Gemini response received successfully.");
        System.out.println("Response: " + response);
    }
}
