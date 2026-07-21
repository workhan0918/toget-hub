package com.togethub.task.dto.request;

import java.time.LocalDateTime;

public record TaskCreateRequest(
        Long projectId,
        Long assigneeId,
        String title,
        String description,
        Long statusId,
        LocalDateTime dueDate
) {}