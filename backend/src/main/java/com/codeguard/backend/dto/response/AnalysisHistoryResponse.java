
package com.codeguard.backend.dto.response;

import com.codeguard.backend.entity.Analysis;

import java.time.LocalDateTime;

public record AnalysisHistoryResponse(
        Long id,
        Long projectId,
        String status,
        int findingCount,
        LocalDateTime createdAt
) {
    public static AnalysisHistoryResponse from(Analysis analysis) {
        return new AnalysisHistoryResponse(
                analysis.getId(),
                analysis.getProject() != null
                        ? analysis.getProject().getId()
                        : null,
                analysis.getStatus(),
                analysis.getFindingCount(),
                analysis.getCreatedAt()
        );
    }
}
