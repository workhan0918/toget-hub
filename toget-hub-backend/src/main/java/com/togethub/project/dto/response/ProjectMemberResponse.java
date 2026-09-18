package com.togethub.project.dto.response;

import com.togethub.auth.domain.User;
import com.togethub.project.domain.ProjectMember;

import java.time.LocalDateTime;

public record ProjectMemberResponse(
        Long userId,
        String name,
        String role,
        LocalDateTime joinedAt
) {

    public static ProjectMemberResponse from(ProjectMember member) {
        User user = member.getUser();

        return new ProjectMemberResponse(
                user.getId(),
                user.getName(),
                member.getRole().name(),
                member.getJoinedAt()
        );
    }
}
