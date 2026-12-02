
package com.codeguard.backend.dto.response;

import java.util.Map;

public record AnalysisAnalyticsResponse(
        long totalAnalyses,
        long totalFindings,
        long completedAnalyses,
        Map<String, Long> severityCounts
) {
}
