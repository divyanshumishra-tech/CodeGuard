
package com.codeguard.backend.dto.response;

import org.springframework.data.domain.Page;

import java.util.List;

public record AnalysisHistoryPageResponse(
        List<AnalysisHistoryResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last,
        boolean empty
) {
    public static AnalysisHistoryPageResponse from(
            Page<AnalysisHistoryResponse> result) {
        return new AnalysisHistoryPageResponse(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast(),
                result.isEmpty()
        );
    }
}
