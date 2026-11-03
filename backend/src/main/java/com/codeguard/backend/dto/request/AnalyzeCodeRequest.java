
package com.codeguard.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AnalyzeCodeRequest(

        @NotBlank(message = "Source code must not be empty")
        @Size(max = 200000, message = "Source code must not exceed 200,000 characters")
        String sourceCode,

        @Positive(message = "Project ID must be a positive number")
        Long projectId

) {
}
