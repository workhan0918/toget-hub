package com.togethub.workspaces.dto.response;

import com.togethub.auth.domain.User;
import com.togethub.workspaces.domain.WorkspaceMember;

import java.time.LocalDateTime;

public record WorkspaceMemberResponse(
        Long userId,
        String name,
        String email,
        String role,
        LocalDateTime joinedAt
) {
    public static WorkspaceMemberResponse from(WorkspaceMember member) {
        User user = member.getUser();

        return new WorkspaceMemberResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                member.getRole().name(),
                member.getJoinedAt()
        );
    }
}
