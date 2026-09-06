package com.togethub.task.dto.request;

import java.time.LocalDateTime;

public record TaskCreateRequest(
        Long assigneeId,
        String title,
        String description,
        Long statusId,
        LocalDateTime dueDate
) {}