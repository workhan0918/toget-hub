package com.togethub.workspaces.dto.response;

import com.togethub.workspaces.domain.Workspaces;

public record WorkspaceUpdateResponse(
        Long id,
        String name,
        String description
) {
    public static WorkspaceUpdateResponse from(Workspaces workspaces) {
        return new WorkspaceUpdateResponse(
                workspaces.getId(),
                workspaces.getName(),
                workspaces.getDescription()
        );
    }
}
