package com.codeguard.backend.service;

import com.codeguard.backend.dto.request.CreateProjectRequest;
import com.codeguard.backend.dto.response.ProjectResponse;

import java.util.List;

public interface ProjectService {

    ProjectResponse createProject(CreateProjectRequest request);

    List<ProjectResponse> getMyProjects();

    ProjectResponse getProjectById(Long id);

    void deleteProject(Long id);
}