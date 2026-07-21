package com.togethub.workspaces.dto.request;

import jakarta.validation.constraints.NotBlank;

public record WorkspaceCreateRequest(
        @NotBlank String name,
        String description
) {
}
