package com.togethub.workspaces.dto.request;

import jakarta.validation.constraints.NotBlank;

public record WorkSpaceUpdateRequest(
        @NotBlank String name,
        String description
) {
}
