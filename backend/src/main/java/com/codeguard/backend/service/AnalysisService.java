
package com.codeguard.backend.service;

import com.codeguard.backend.analyzer.AnalysisFinding;
import com.codeguard.backend.analyzer.JavaCodeAnalyzer;
import com.codeguard.backend.dto.request.AnalyzeCodeRequest;
import com.codeguard.backend.dto.response.AnalysisDetailResponse;
import com.codeguard.backend.dto.response.AnalysisHistoryResponse;
import com.codeguard.backend.dto.response.AnalyzeCodeResponse;
import com.codeguard.backend.entity.Analysis;
import com.codeguard.backend.entity.User;
import com.codeguard.backend.repository.AnalysisRepository;
import com.codeguard.backend.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.codeguard.backend.dto.response.AnalysisHistoryPageResponse;
import com.codeguard.backend.entity.Project;
import com.codeguard.backend.repository.ProjectRepository;
import com.codeguard.backend.service.impl.AIRecommendationService;




import com.codeguard.backend.dto.response.AnalysisAnalyticsResponse;
import java.util.LinkedHashMap;
import java.util.Map;



import java.util.List;

@Service
public class AnalysisService {

        private final JavaCodeAnalyzer analyzer;
        private final AnalysisRepository analysisRepository;
        private final UserRepository userRepository;
        private final ProjectRepository projectRepository;
        private final AIRecommendationService aiRecommendationService;


        public AnalysisService(
                AnalysisRepository analysisRepository,
                UserRepository userRepository,
                ProjectRepository projectRepository,
                AIRecommendationService aiRecommendationService) {

        this.analyzer = new JavaCodeAnalyzer();
        this.analysisRepository = analysisRepository;
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.aiRecommendationService = aiRecommendationService;
        }

        @Transactional(readOnly = true)
        public String generateRecommendations(
                Long id,
                Authentication authentication) {

        AnalysisDetailResponse analysisDetail =
                getAnalysisById(id, authentication);

        return aiRecommendationService.generateRecommendations(
                analysisDetail.findings());
        }


        @Transactional
        public AnalyzeCodeResponse analyzeCode(
                        AnalyzeCodeRequest request,
                        Authentication authentication) {
                List<AnalysisFinding> findings = analyzer.analyze(request.sourceCode());

                String email = authentication.getName();

                User user = userRepository.findByEmail(email)
                                .orElseThrow(() -> new IllegalStateException(
                                                "Authenticated user not found"));
                Project project = null;

                        if (request.projectId() != null) {
                        project = projectRepository.findByIdAndUser(request.projectId(), user)
                                .orElseThrow(() -> new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Project not found"));
                        }
                
                Analysis analysis = Analysis.builder()
                                .sourceCode(request.sourceCode())
                                .status("COMPLETED")
                                .findingCount(findings.size())
                                .findings(findings)
                                .user(user)
                                .project(project)
                                .build();

                Analysis savedAnalysis = analysisRepository.save(analysis);

                return new AnalyzeCodeResponse(
                                savedAnalysis.getId(),
                                "COMPLETED",
                                findings.size(),
                                findings);

        }

        @Transactional(readOnly = true)
        public AnalysisHistoryPageResponse getAnalysisHistory(
                        Authentication authentication,
                        int page,
                        int size) {
                if (page < 0) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Page number cannot be negative");
                }

                if (size < 1 || size > 100) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Page size must be between 1 and 100");
                }

                String email = authentication.getName();

                User user = userRepository.findByEmail(email)
                                .orElseThrow(() -> new IllegalStateException(
                                                "Authenticated user not found"));

                Pageable pageable = PageRequest.of(
                                page,
                                size,
                                Sort.by(
                                                Sort.Order.desc("createdAt"),
                                                Sort.Order.desc("id")));

                Page<AnalysisHistoryResponse> historyPage = analysisRepository
                        .findAllByUser(user, pageable)
                        .map(AnalysisHistoryResponse::from);

                return AnalysisHistoryPageResponse.from(historyPage);
        }

        @Transactional(readOnly = true)
        public AnalysisDetailResponse getAnalysisById(
                        Long id,
                        Authentication authentication) {
                String email = authentication.getName();

                User user = userRepository.findByEmail(email)
                                .orElseThrow(() -> new IllegalStateException(
                                                "Authenticated user not found"));

                Analysis analysis = analysisRepository.findByIdAndUser(id, user)
        .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Analysis not found"));

                return AnalysisDetailResponse.from(analysis);
        }
        
@Transactional(readOnly = true)
public AnalysisAnalyticsResponse getAnalysisAnalytics(
        Authentication authentication) {

    String email = authentication.getName();

    User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new IllegalStateException(
                    "Authenticated user not found"));

    Long userId = user.getId();

    Map<String, Long> severityCounts = new LinkedHashMap<>();
    severityCounts.put("CRITICAL", 0L);
    severityCounts.put("HIGH", 0L);
    severityCounts.put("MEDIUM", 0L);
    severityCounts.put("LOW", 0L);
    severityCounts.put("INFO", 0L);

    for (Object[] row :
            analysisRepository.countFindingsBySeverityForUser(userId)) {

        String severity = (String) row[0];
        long count = ((Number) row[1]).longValue();

        if (severity != null && severityCounts.containsKey(severity)) {
            severityCounts.put(severity, count);
        }
    }

    return new AnalysisAnalyticsResponse(
            analysisRepository.countByUser_Id(userId),
            analysisRepository.countFindingObjectsByUserId(userId),
            analysisRepository.countByUser_IdAndStatus(
                    userId, "COMPLETED"),
            severityCounts
    );
}


}
