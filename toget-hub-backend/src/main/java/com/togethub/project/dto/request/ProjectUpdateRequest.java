package com.togethub.project.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ProjectUpdateRequest(
        @NotBlank String name,
        String description
) {
}
