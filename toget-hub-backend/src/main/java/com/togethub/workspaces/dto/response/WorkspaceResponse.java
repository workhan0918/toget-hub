package com.togethub.workspaces.dto.response;

import com.togethub.workspaces.domain.Workspaces;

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
    public static WorkspaceResponse from(Workspaces workspaces) {
        return new WorkspaceResponse(
                workspaces.getId(),
                workspaces.getName(),
                workspaces.getDescription(),
                workspaces.getOwner().getId(),
                workspaces.getOwner().getName(),
                workspaces.getCreatedAt(),
                workspaces.getUpdatedAt()
        );
    }
}
