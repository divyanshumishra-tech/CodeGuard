
package com.codeguard.backend.dto.response;

import com.codeguard.backend.analyzer.AnalysisFinding;
import com.codeguard.backend.entity.Analysis;

import java.time.LocalDateTime;
import java.util.List;

public record AnalysisDetailResponse(
        Long id,
        Long projectId,
        String status,
        String sourceCode,
        int findingCount,
        List<AnalysisFinding> findings,
        LocalDateTime createdAt
) {
    public static AnalysisDetailResponse from(Analysis analysis) {
        return new AnalysisDetailResponse(
                analysis.getId(),
                analysis.getProject() != null
                        ? analysis.getProject().getId()
                        : null,
                analysis.getStatus(),
                analysis.getSourceCode(),
                analysis.getFindingCount(),
                analysis.getFindings(),
                analysis.getCreatedAt()
        );
    }
}
