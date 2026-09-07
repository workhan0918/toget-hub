// ProjectResponse.java
package com.togethub.project.dto.response;

import com.togethub.project.domain.Project;

import java.time.LocalDateTime;

public record ProjectResponse(
        Long id,
        Long workspaceId,
        String name,
        String description,
        Long ownerId,
        String ownerName,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ProjectResponse from(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getWorkspace().getId(),
                project.getName(),
                project.getDescription(),
                project.getOwner().getId(),
                project.getOwner().getName(),
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }
}