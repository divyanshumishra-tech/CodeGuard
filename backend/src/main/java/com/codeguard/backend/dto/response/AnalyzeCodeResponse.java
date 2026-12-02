
package com.codeguard.backend.dto.response;

import com.codeguard.backend.analyzer.AnalysisFinding;

import java.util.List;

public record AnalyzeCodeResponse(
        Long id,
        String status,
        int findingCount,
        List<AnalysisFinding> findings
) {
}
