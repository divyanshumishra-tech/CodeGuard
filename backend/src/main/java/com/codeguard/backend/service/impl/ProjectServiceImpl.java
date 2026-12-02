package com.codeguard.backend.service.impl;

import com.codeguard.backend.dto.request.CreateProjectRequest;
import com.codeguard.backend.dto.response.ProjectResponse;
import com.codeguard.backend.entity.Project;
import com.codeguard.backend.entity.User;
import com.codeguard.backend.repository.ProjectRepository;
import com.codeguard.backend.repository.UserRepository;
import com.codeguard.backend.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;



import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    @Override
    public ProjectResponse createProject(CreateProjectRequest request) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Project project = Project.builder()
                .projectName(request.getProjectName())
                .description(request.getDescription())
                .language(request.getLanguage())
                .user(user)
                .build();

        Project savedProject = projectRepository.save(project);

        return ProjectResponse.builder()
                .id(savedProject.getId())
                .projectName(savedProject.getProjectName())
                .description(savedProject.getDescription())
                .language(savedProject.getLanguage())
                .createdAt(savedProject.getCreatedAt())
                .build();
    }

    @Override
    public List<ProjectResponse> getMyProjects() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        return projectRepository.findByUser(user)
                .stream()
                .map(project -> ProjectResponse.builder()
                        .id(project.getId())
                        .projectName(project.getProjectName())
                        .description(project.getDescription())
                        .language(project.getLanguage())
                        .createdAt(project.getCreatedAt())
                        .build())
                .toList();
    }

    @Override
    public ProjectResponse getProjectById(Long id) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Project project = projectRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResponseStatusException(
        HttpStatus.NOT_FOUND, "Project not found"));
        return ProjectResponse.builder()
                .id(project.getId())
                .projectName(project.getProjectName())
                .description(project.getDescription())
                .language(project.getLanguage())
                .createdAt(project.getCreatedAt())
                .build();
    }

    @Override
    public void deleteProject(Long id) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Project project = projectRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResponseStatusException(
        HttpStatus.NOT_FOUND, "Project not found"));
        projectRepository.delete(project);
    }
}