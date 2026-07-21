package com.togethub.workspaces.dto.response;

import com.togethub.workspaces.domain.Workspace;

import java.time.LocalDateTime;

public record WorkspaceResponse(
        Long id,
        String name,
        String description,
        Long ownerId,
        String ownerName,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    // DTO 변환
    public static WorkspaceResponse from(Workspace workspace) {
        return new WorkspaceResponse(
                workspace.getId(),
                workspace.getName(),
                workspace.getDescription(),
                workspace.getOwner().getId(),
                workspace.getOwner().getName(),
                workspace.getCreatedAt(),
                workspace.getUpdatedAt()
        );
    }
}
