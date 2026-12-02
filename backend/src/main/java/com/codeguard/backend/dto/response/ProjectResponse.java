package com.codeguard.backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class ProjectResponse {

    private Long id;

    private String projectName;

    private String description;

    private String language;

    private LocalDateTime createdAt;
}