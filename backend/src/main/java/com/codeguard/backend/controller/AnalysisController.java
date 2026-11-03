
package com.codeguard.backend.controller;

import com.codeguard.backend.dto.request.AnalyzeCodeRequest;
import com.codeguard.backend.dto.response.AnalysisDetailResponse;
import com.codeguard.backend.dto.response.AnalysisHistoryPageResponse;
import com.codeguard.backend.dto.response.AnalyzeCodeResponse;
import com.codeguard.backend.service.AnalysisService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.codeguard.backend.service.impl.AIRecommendationService;
import com.codeguard.backend.dto.response.AnalysisAnalyticsResponse;


@RestController
@RequestMapping("/api/analyses")
@RequiredArgsConstructor
public class AnalysisController {

    private final AnalysisService analysisService;

    @PostMapping
    public ResponseEntity<AnalyzeCodeResponse> analyzeCode(
            @Valid @RequestBody AnalyzeCodeRequest request,
            Authentication authentication
    ) {
        AnalyzeCodeResponse response =
                analysisService.analyzeCode(request, authentication);

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<AnalysisHistoryPageResponse> getAnalysisHistory(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        AnalysisHistoryPageResponse history =
                analysisService.getAnalysisHistory(
                        authentication,
                        page,
                        size
                );

        return ResponseEntity.ok(history);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AnalysisDetailResponse> getAnalysisById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        AnalysisDetailResponse response =
                analysisService.getAnalysisById(id, authentication);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/recommendations")
public ResponseEntity<String> generateRecommendations(
        @PathVariable Long id,
        Authentication authentication) {

    String recommendations =
            analysisService.generateRecommendations(id, authentication);

    return ResponseEntity.ok(recommendations);
}


@GetMapping("/analytics")
public ResponseEntity<AnalysisAnalyticsResponse> getAnalysisAnalytics(
        Authentication authentication) {

    return ResponseEntity.ok(
            analysisService.getAnalysisAnalytics(authentication));
}

}
