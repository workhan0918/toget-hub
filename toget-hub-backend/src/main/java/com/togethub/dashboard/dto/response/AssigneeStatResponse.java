package com.togethub.dashboard.dto.response;

public record AssigneeStatResponse(
        Long assigneeId,
        String assigneeName,
        long taskCount
) {
}
