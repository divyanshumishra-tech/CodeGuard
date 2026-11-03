
package com.codeguard.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.hamcrest.Matchers.is;
import com.codeguard.backend.security.JwtService;

import com.codeguard.backend.config.GeminiConfig.GeminiConfiguration;
import org.springframework.beans.factory.annotation.Qualifier;




import java.util.Map;
import java.util.UUID;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.util.Date;

import com.codeguard.backend.service.impl.AIRecommendationService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.Mockito.verifyNoInteractions;






@SpringBootTest
@AutoConfigureMockMvc
class BackendApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    private final JsonMapper objectMapper = JsonMapper.builder().build();

    @MockitoBean
private AIRecommendationService aiRecommendationService;


    @Autowired
    private JwtService jwtService;
    @Test
    void contextLoads() {
    }

    @Test
    void analysisHistoryShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/analyses"))
                .andExpect(status().isForbidden());
    }


@Test
void analysisHistoryShouldRejectInvalidBearerToken() throws Exception {
    mockMvc.perform(get("/api/analyses")
                    .header("Authorization", "Bearer invalid.token.value"))
            .andExpect(status().isForbidden());
}


    @Test
    void analysisDetailsShouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/analyses/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void creatingAnalysisShouldRequireAuthentication() throws Exception {
        mockMvc.perform(post("/api/analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceCode\":\"class Example {}\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCannotAccessAnotherUsersAnalysis() throws Exception {
        String suffix = UUID.randomUUID().toString();

        String emailA = "usera-" + suffix + "@example.com";
        String emailB = "userb-" + suffix + "@example.com";
        String password = "TestPassword123!";

        registerUser("User A", emailA, password);
        registerUser("User B", emailB, password);

        String tokenA = loginUser(emailA, password);
        String tokenB = loginUser(emailB, password);

        MvcResult createResult = mockMvc.perform(post("/api/analyses")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sourceCode": "class IsolationTest { public void run() {} }"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode createdAnalysis = objectMapper.readTree(
                createResult.getResponse().getContentAsString());

        JsonNode idNode = createdAnalysis.get("id");

        if (idNode == null || !idNode.isNumber()) {
            throw new AssertionError(
                    "Analysis response did not contain a numeric id: "
                            + createdAnalysis);
        }

        long analysisId = idNode.asLong();

        // User A must be able to retrieve their own analysis.
        mockMvc.perform(get("/api/analyses/" + analysisId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        // User B must not be able to retrieve User A's analysis.
        mockMvc.perform(get("/api/analyses/" + analysisId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // User B's history must not contain User A's analysis.
        MvcResult historyResult = mockMvc.perform(
                        get("/api/analyses")
                                .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode history = objectMapper.readTree(
                historyResult.getResponse().getContentAsString());

        assertFalse(
                containsAnalysisId(history, analysisId),
                "User B's analysis history must not contain User A's analysis"
        );
    }

@Test
void analysisRequestWithBlankSourceCodeShouldReturnValidationError()
        throws Exception {

    String email = "blank-source-" + UUID.randomUUID() + "@example.com";
    String password = "TestPassword123!";

    registerUser("Validation User", email, password);
    String token = loginUser(email, password);

    mockMvc.perform(post("/api/analyses")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"sourceCode": ""}
                            """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error", is("Invalid request")))
            .andExpect(jsonPath(
                    "$.message",
                    is("Source code must not be empty")
            ));
}

@Test
void malformedAnalysisRequestShouldReturnSafeError()
        throws Exception {

    String email = "malformed-json-" + UUID.randomUUID() + "@example.com";
    String password = "TestPassword123!";

    registerUser("Malformed Request User", email, password);
    String token = loginUser(email, password);

    mockMvc.perform(post("/api/analyses")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{invalid-json"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error", is("Invalid request")))
            .andExpect(jsonPath(
                    "$.message",
                    is("Request body is missing or malformed")
            ));
}



@Test
void analysisHistoryShouldRejectNegativePage() throws Exception {
    String suffix = UUID.randomUUID().toString();
    String email = "pagination-" + suffix + "@example.com";
    String password = "TestPassword123!";

    registerUser("Pagination User", email, password);
    String token = loginUser(email, password);

    mockMvc.perform(get("/api/analyses")
                    .param("page", "-1")
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isBadRequest());
}

@Test
void analysisHistoryShouldRejectInvalidPageSize() throws Exception {
    String suffix = UUID.randomUUID().toString();
    String email = "pagination-" + suffix + "@example.com";
    String password = "TestPassword123!";

    registerUser("Pagination User", email, password);
    String token = loginUser(email, password);

    mockMvc.perform(get("/api/analyses")
                    .param("size", "101")
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isBadRequest());
}
@Test
void analysisHistoryShouldReturnPaginationMetadata() throws Exception {
    String suffix = UUID.randomUUID().toString();
    String email = "metadata-" + suffix + "@example.com";
    String password = "TestPassword123!";

    registerUser("Metadata User", email, password);
    String token = loginUser(email, password);

    mockMvc.perform(get("/api/analyses")
                    .param("page", "0")
                    .param("size", "10")
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.page", is(0)))
            .andExpect(jsonPath("$.size", is(10)))
            .andExpect(jsonPath("$.totalElements", is(0)))
            .andExpect(jsonPath("$.totalPages", is(0)))
            .andExpect(jsonPath("$.first", is(true)))
            .andExpect(jsonPath("$.last", is(true)))
            .andExpect(jsonPath("$.empty", is(true)));
}


@Test
void createdAnalysisShouldPersistSourceCodeAndFindings() throws Exception {
    String suffix = UUID.randomUUID().toString();
    String email = "persistence-" + suffix + "@example.com";
    String password = "TestPassword123!";
    String sourceCode =
            "class PersistenceTest { public void run() {} }";

    registerUser("Persistence User", email, password);
    String token = loginUser(email, password);

    MvcResult createResult = mockMvc.perform(post("/api/analyses")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(
                            Map.of("sourceCode", sourceCode))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").exists())
            .andReturn();

    JsonNode created = objectMapper.readTree(
            createResult.getResponse().getContentAsString());

    long analysisId = created.get("id").asLong();

    mockMvc.perform(get("/api/analyses/" + analysisId)
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is((int) analysisId)))
            .andExpect(jsonPath("$.sourceCode", is(sourceCode)))
            .andExpect(jsonPath("$.status", is("COMPLETED")))
            .andExpect(jsonPath("$.findings").isArray())
            .andExpect(jsonPath("$.findingCount").isNumber())
            .andExpect(jsonPath("$.createdAt").exists());
}

@Test
void analysisHistoryShouldPaginateExistingRecords() throws Exception {
    String suffix = UUID.randomUUID().toString();
    String email = "history-page-" + suffix + "@example.com";
    String password = "TestPassword123!";
    String token;

    registerUser("History User", email, password);
    token = loginUser(email, password);

    for (int i = 0; i < 3; i++) {
        mockMvc.perform(post("/api/analyses")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("sourceCode",
                                        "class Example" + i + " {}"))))
                .andExpect(status().isOk());
    }

    mockMvc.perform(get("/api/analyses")
                    .param("page", "0")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()", is(2)))
            .andExpect(jsonPath("$.page", is(0)))
            .andExpect(jsonPath("$.size", is(2)))
            .andExpect(jsonPath("$.totalElements", is(3)))
            .andExpect(jsonPath("$.totalPages", is(2)))
            .andExpect(jsonPath("$.first", is(true)))
            .andExpect(jsonPath("$.last", is(false)))
            .andExpect(jsonPath("$.empty", is(false)));

    mockMvc.perform(get("/api/analyses")
                    .param("page", "1")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()", is(1)))
            .andExpect(jsonPath("$.page", is(1)))
            .andExpect(jsonPath("$.totalElements", is(3)))
            .andExpect(jsonPath("$.last", is(true)));
}

@Test
void analysisHistoryShouldReturnNewestRecordsFirst() throws Exception {
    String suffix = UUID.randomUUID().toString();
    String email = "history-order-" + suffix + "@example.com";
    String password = "TestPassword123!";

    registerUser("History Order User", email, password);
    String token = loginUser(email, password);

    long firstId = createAnalysisAndGetId(
            token, "class FirstAnalysis {}");
    long secondId = createAnalysisAndGetId(
            token, "class SecondAnalysis {}");
    long thirdId = createAnalysisAndGetId(
            token, "class ThirdAnalysis {}");

    mockMvc.perform(get("/api/analyses")
                    .param("page", "0")
                    .param("size", "10")
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()", is(3)))
            .andExpect(jsonPath("$.content[0].id", is((int) thirdId)))
            .andExpect(jsonPath("$.content[1].id", is((int) secondId)))
            .andExpect(jsonPath("$.content[2].id", is((int) firstId)));
}



@Test
void creatingAnalysisWithOwnProjectShouldSucceed() throws Exception {
    String email = "project-owner-" + UUID.randomUUID() + "@example.com";
    String password = "TestPassword123!";

    registerUser("Project Owner", email, password);
    String token = loginUser(email, password);

    Long projectId = createProjectAndGetId(token, "CodeGuard Test Project");

    String requestBody = """
            {
                "sourceCode": "class Example { void run() {} }",
                "projectId": %d
            }
            """.formatted(projectId);

    MvcResult analysisResult = mockMvc.perform(post("/api/analyses")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.status", is("COMPLETED")))
            .andReturn();

    JsonNode analysisResponse = JsonMapper.builder()
            .build()
            .readTree(analysisResult.getResponse().getContentAsString());

    long analysisId = analysisResponse.get("id").asLong();

    mockMvc.perform(get("/api/analyses/" + analysisId)
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.projectId", is(projectId.intValue())));

}


@Test
void userCanRetrieveOwnProject() throws Exception {
    String email = "project-reader-" + UUID.randomUUID() + "@example.com";
    String password = "TestPassword123!";

    registerUser("Project Reader", email, password);
    String token = loginUser(email, password);

    Long projectId = createProjectAndGetId(token, "My Private Project");

    mockMvc.perform(get("/api/projects/" + projectId)
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(projectId.intValue())))
            .andExpect(jsonPath("$.projectName", is("My Private Project")));
}

@Test
void userCannotRetrieveOrDeleteAnotherUsersProject() throws Exception {
    String suffix = UUID.randomUUID().toString();
    String password = "TestPassword123!";

    String emailA = "project-user-a-" + suffix + "@example.com";
    String emailB = "project-user-b-" + suffix + "@example.com";

    registerUser("Project User A", emailA, password);
    registerUser("Project User B", emailB, password);

    String tokenA = loginUser(emailA, password);
    String tokenB = loginUser(emailB, password);

    Long projectId = createProjectAndGetId(tokenA, "User A Protected Project");

    // User B must not retrieve User A's project.
    mockMvc.perform(get("/api/projects/" + projectId)
                    .header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isNotFound());

    // User B must not delete User A's project.
    mockMvc.perform(delete("/api/projects/" + projectId)
                    .header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isNotFound());

    // The project must still exist for its owner.
    mockMvc.perform(get("/api/projects/" + projectId)
                    .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(projectId.intValue())))
            .andExpect(jsonPath("$.projectName", is("User A Protected Project")));
}





@Test
void userCannotCreateAnalysisForAnotherUsersProject() throws Exception {
    String password = "TestPassword123!";

    String emailA = "owner-a-" + UUID.randomUUID() + "@example.com";
    String emailB = "owner-b-" + UUID.randomUUID() + "@example.com";

    registerUser("Owner A", emailA, password);
    registerUser("Owner B", emailB, password);

    String tokenA = loginUser(emailA, password);
    String tokenB = loginUser(emailB, password);

    Long projectIdOwnedByB =
            createProjectAndGetId(tokenB, "Owner B Private Project");

    String requestBody = """
            {
                "sourceCode": "class Example { void run() {} }",
                "projectId": %d
            }
            """.formatted(projectIdOwnedByB);

    mockMvc.perform(post("/api/analyses")
                    .header("Authorization", "Bearer " + tokenA)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
            .andExpect(status().isNotFound());
}



@Test
void creatingAnalysisWithoutProjectShouldReturnNullProjectId() throws Exception {
    String email = "no-project-" + UUID.randomUUID() + "@example.com";
    String password = "TestPassword123!";

    registerUser("No Project User", email, password);
    String token = loginUser(email, password);

    String requestBody = """
            {
                "sourceCode": "class Example { void run() {} }"
            }
            """;

    MvcResult result = mockMvc.perform(post("/api/analyses")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
            .andExpect(status().isOk())
            .andReturn();

    JsonNode response = JsonMapper.builder()
            .build()
            .readTree(result.getResponse().getContentAsString());

    long analysisId = response.get("id").asLong();

    mockMvc.perform(get("/api/analyses/" + analysisId)
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.projectId").value(org.hamcrest.Matchers.nullValue()));

    mockMvc.perform(get("/api/analyses")
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].projectId")
                    .value(org.hamcrest.Matchers.nullValue()));
}


    @Autowired
    @Qualifier("geminiConfiguration")
    private GeminiConfiguration geminiConfiguration;

    @Test
    void geminiConfigurationShouldLoadApiKey() {
        assertTrue(
                geminiConfiguration.isConfigured(),
                "Gemini API key should be configured"
        );
    }




private Long createProjectAndGetId(String token, String projectName) throws Exception {
    String requestBody = """
            {
                "projectName": "%s",
                "description": "Integration test project",
                "language": "Java"
            }
            """.formatted(projectName);

    MvcResult result = mockMvc.perform(post("/api/projects")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
            .andExpect(status().isCreated())
            .andReturn();

    JsonNode response = JsonMapper.builder()
            .build()
            .readTree(result.getResponse().getContentAsString());

    return response.get("id").asLong();
}






private long createAnalysisAndGetId(String token, String sourceCode)
        throws Exception {
    String response = mockMvc.perform(post("/api/analyses")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(
                            Map.of("sourceCode", sourceCode))))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    return objectMapper.readTree(response).get("id").asLong();
}



    private void registerUser(
            String fullName,
            String email,
            String password) throws Exception {

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of(
                                        "fullName", fullName,
                                        "email", email,
                                        "password", password
                                ))))
                .andExpect(status().isCreated());
    }

    private String loginUser(
            String email,
            String password) throws Exception {

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of(
                                        "email", email,
                                        "password", password
                                ))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(
                result.getResponse().getContentAsString());

        JsonNode tokenNode = response.get("token");

        if (tokenNode == null || tokenNode.asText().isBlank()) {
            throw new AssertionError(
                    "Login response did not contain a JWT token: " + response);
        }

        return tokenNode.asText();
    }

    private boolean containsAnalysisId(JsonNode node, long analysisId) {
        if (node.isObject()) {
            JsonNode id = node.get("id");

            if (id != null && id.isNumber()
                    && id.asLong() == analysisId) {
                return true;
            }

            var fields = node.fields();

            while (fields.hasNext()) {
                if (containsAnalysisId(
                        fields.next().getValue(), analysisId)) {
                    return true;
                }
            }
        } else if (node.isArray()) {
            for (JsonNode item : node) {
                if (containsAnalysisId(item, analysisId)) {
                    return true;
                }
            }
        }

        return false;
    }



@Test
void analyticsShouldReturnZeroCountsForNewUser() throws Exception {
    String email = "analytics-empty-" + UUID.randomUUID() + "@example.com";
    String password = "TestPassword123!";

    registerUser("Analytics Empty User", email, password);
    String token = loginUser(email, password);

    mockMvc.perform(get("/api/analyses/analytics")
                    .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalAnalyses", is(0)))
            .andExpect(jsonPath("$.totalFindings", is(0)))
            .andExpect(jsonPath("$.completedAnalyses", is(0)))
            .andExpect(jsonPath("$.severityCounts.CRITICAL", is(0)))
            .andExpect(jsonPath("$.severityCounts.HIGH", is(0)))
            .andExpect(jsonPath("$.severityCounts.MEDIUM", is(0)))
            .andExpect(jsonPath("$.severityCounts.LOW", is(0)))
            .andExpect(jsonPath("$.severityCounts.INFO", is(0)));
}

@Test
void analyticsShouldRequireAuthentication() throws Exception {
    mockMvc.perform(get("/api/analyses/analytics"))
            .andExpect(status().isForbidden());
}



@Test
void analyticsShouldCountFindingsForCurrentUserOnly() throws Exception {
    String emailA = "analytics-owner-" + UUID.randomUUID() + "@example.com";
    String emailB = "analytics-other-" + UUID.randomUUID() + "@example.com";
    String password = "TestPassword123!";

    registerUser("Analytics Owner", emailA, password);
    registerUser("Analytics Other", emailB, password);

    String tokenA = loginUser(emailA, password);
    String tokenB = loginUser(emailB, password);

    createAnalysisAndGetId(
            tokenA,
            "class AnalyticsOwner { void run() { System.out.println(\"owner\"); } }"
    );

    createAnalysisAndGetId(
            tokenB,
            "class AnalyticsOther { void run() { System.out.println(\"other\"); } }"
    );

    for (String token : List.of(tokenA, tokenB)) {
        MvcResult result = mockMvc.perform(get("/api/analyses/analytics")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAnalyses", is(1)))
                .andExpect(jsonPath("$.completedAnalyses", is(1)))
                .andReturn();

        JsonNode analytics = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        long severityTotal = 0;
        for (String severity : List.of(
                "CRITICAL", "HIGH", "MEDIUM", "LOW", "INFO")) {
            severityTotal += analytics.path("severityCounts")
                    .path(severity)
                    .asLong();
        }

        assertEquals(
                analytics.path("totalFindings").asLong(),
                severityTotal,
                "Total findings must equal the sum of severity counts"
        );
    }
}


@Test
void analysisHistoryShouldRejectExpiredBearerToken() throws Exception {
    String secret = System.getenv("JWT_SECRET");

    if (secret == null || secret.isBlank()) {
        throw new IllegalStateException(
                "JWT_SECRET must be configured for this test");
    }

    SecretKey signingKey = Keys.hmacShaKeyFor(
            Decoders.BASE64.decode(secret));

    Date now = new Date();

    String expiredToken = Jwts.builder()
            .subject("expired-user@example.com")
            .issuedAt(new Date(now.getTime() - 120_000))
            .expiration(new Date(now.getTime() - 60_000))
            .signWith(signingKey, Jwts.SIG.HS256)
            .compact();

    mockMvc.perform(get("/api/analyses")
                    .header("Authorization", "Bearer " + expiredToken))
            .andExpect(status().isForbidden());
}


@Test
void userCannotGenerateRecommendationsForAnotherUsersAnalysis()
        throws Exception {
    String suffix = UUID.randomUUID().toString();
    String emailA = "reco-usera-" + suffix + "@example.com";
    String emailB = "reco-userb-" + suffix + "@example.com";
    String password = "TestPassword123!";

    registerUser("Recommendation User A", emailA, password);
    registerUser("Recommendation User B", emailB, password);

    String tokenA = loginUser(emailA, password);
    String tokenB = loginUser(emailB, password);

    MvcResult createResult = mockMvc.perform(post("/api/analyses")
                    .header("Authorization", "Bearer " + tokenA)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                              "sourceCode": "class IsolationTest { public void run() {} }"
                            }
                            """))
            .andExpect(status().isOk())
            .andReturn();

    JsonNode createdAnalysis = objectMapper.readTree(
            createResult.getResponse().getContentAsString());

    JsonNode idNode = createdAnalysis.get("id");

    if (idNode == null || !idNode.isNumber()) {
        throw new AssertionError(
                "Analysis response did not contain a numeric id: "
                        + createdAnalysis);
    }

    long analysisId = idNode.asLong();

    // User A can access the recommendations endpoint for their own analysis.
    // Mock the AI recommendation service if this test class uses a mock;
    // do not depend on a live Gemini API call.
    mockMvc.perform(post(
                    "/api/analyses/" + analysisId + "/recommendations")
                    .header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isNotFound());
}






}
