
package com.codeguard.backend.service.impl;

import com.codeguard.backend.analyzer.AnalysisFinding;
import com.codeguard.backend.analyzer.AnalysisFinding.Severity;
import com.codeguard.backend.service.GeminiClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertTrue;






import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class AIRecommendationServiceTest {

    @Mock
    private GeminiClient geminiClient;

    @InjectMocks
    private AIRecommendationService recommendationService;

    @Test
    void shouldReturnGeminiRecommendations() {
        AnalysisFinding finding = new AnalysisFinding(
                "JAVA-004",
                Severity.HIGH,
                12,
                "Possible hardcoded credential",
                "password = \"[REDACTED]\"",
                "A credential may be exposed in source code.",
                "Use an environment variable."
        );

        when(geminiClient.generateText(anyString()))
                .thenReturn("## Recommended fix\nUse a secrets manager.");

        String result = recommendationService.generateRecommendations(
                List.of(finding)
        );

        assertEquals(
                "## Recommended fix\nUse a secrets manager.",
                result
        );

        verify(geminiClient).generateText(anyString());
    }

    @Test
    void shouldReturnMessageWhenFindingsAreEmpty() {
        String result = recommendationService.generateRecommendations(
                List.of()
        );

        assertEquals(
                "No findings are available for recommendations.",
                result
        );

        verify(geminiClient, never()).generateText(anyString());
    }

    @Test
    void shouldReturnMessageWhenFindingsAreNull() {
        String result = recommendationService.generateRecommendations(null);

        assertEquals(
                "No findings are available for recommendations.",
                result
        );

        verify(geminiClient, never()).generateText(anyString());
    }

    @Test
    void shouldPropagateGeminiClientFailure() {
        AnalysisFinding finding = new AnalysisFinding(
                "JAVA-001",
                Severity.LOW,
                5,
                "Empty statement detected",
                ";",
                "An empty statement performs no operation.",
                "Remove it if unnecessary."
        );

        when(geminiClient.generateText(anyString()))
                .thenThrow(new IllegalStateException(
                        "Gemini API request failed with HTTP status 401."
                ));

        assertThrows(
                IllegalStateException.class,
                () -> recommendationService.generateRecommendations(
                        List.of(finding)
                )
        );

        verify(geminiClient).generateText(anyString());
    }
    @Test
void shouldIncludeFindingDetailsInPrompt() {
    AnalysisFinding finding = new AnalysisFinding(
            "JAVA-004",
            Severity.HIGH,
            12,
            "Possible hardcoded credential",
            "password = \"[REDACTED]\"",
            "A credential may be exposed in source code.",
            "Use an environment variable."
    );

    when(geminiClient.generateText(anyString()))
            .thenReturn("Use a secrets manager.");

    recommendationService.generateRecommendations(List.of(finding));

    ArgumentCaptor<String> promptCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(geminiClient).generateText(promptCaptor.capture());

    String prompt = promptCaptor.getValue();

    assertTrue(prompt.contains("JAVA-004"));
    assertTrue(prompt.contains("HIGH"));
    assertTrue(prompt.contains("Line: 12"));
    assertTrue(prompt.contains("Possible hardcoded credential"));
    assertTrue(prompt.contains("password = \"[REDACTED]\""));
    assertTrue(prompt.contains(
            "A credential may be exposed in source code."));
    assertTrue(prompt.contains("Use an environment variable."));
}

@Test
void shouldLimitPromptToTwentyFindings() {
    List<AnalysisFinding> findings = java.util.stream.IntStream
            .rangeClosed(1, 25)
            .mapToObj(i -> new AnalysisFinding(
                    "JAVA-" + i,
                    Severity.LOW,
                    i,
                    "Finding " + i,
                    "Evidence " + i,
                    "Explanation " + i,
                    "Recommendation " + i
            ))
            .toList();

    when(geminiClient.generateText(anyString()))
            .thenReturn("Recommendations generated.");

    recommendationService.generateRecommendations(findings);

    org.mockito.ArgumentCaptor<String> promptCaptor =
            org.mockito.ArgumentCaptor.forClass(String.class);

    verify(geminiClient).generateText(promptCaptor.capture());

    String prompt = promptCaptor.getValue();

    assertTrue(prompt.contains("JAVA-1"));
    assertTrue(prompt.contains("JAVA-20"));
    org.junit.jupiter.api.Assertions.assertFalse(
            prompt.contains("JAVA-21"));
    org.junit.jupiter.api.Assertions.assertFalse(
            prompt.contains("JAVA-25"));
}

@Test
void shouldPrioritizeCriticalFindingBeyondFirstTwenty() {
    List<AnalysisFinding> findings = new java.util.ArrayList<>();

    for (int i = 1; i <= 25; i++) {
        findings.add(new AnalysisFinding(
                "JAVA-" + i,
                Severity.LOW,
                i,
                "Finding " + i,
                "Evidence " + i,
                "Explanation " + i,
                "Recommendation " + i
        ));
    }

    findings.add(20, new AnalysisFinding(
            "JAVA-CRITICAL",
            Severity.CRITICAL,
            100,
            "Critical security issue",
            "Critical evidence",
            "Critical explanation",
            "Fix immediately"
    ));

    when(geminiClient.generateText(anyString()))
            .thenReturn("Recommendations generated.");

    recommendationService.generateRecommendations(findings);

    ArgumentCaptor<String> promptCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(geminiClient).generateText(promptCaptor.capture());

    String prompt = promptCaptor.getValue();

    assertTrue(prompt.contains("JAVA-CRITICAL"));
    assertTrue(prompt.contains("Severity: CRITICAL"));

    // The cap remains 20 findings.
    assertEquals(
            20,
            prompt.split("Rule ID: ", -1).length - 1
    );

    // Twenty lower-severity findings cannot all remain when
    // the critical finding takes priority.
    org.junit.jupiter.api.Assertions.assertFalse(
            prompt.contains("Rule ID: JAVA-20")
    );
}


}
