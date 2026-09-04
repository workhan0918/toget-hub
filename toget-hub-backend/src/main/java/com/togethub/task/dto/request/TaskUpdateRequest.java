package com.togethub.task.dto.request;

import java.time.LocalDateTime;

public record TaskUpdateRequest(
        String title,
        String description,
        Long assigneeId,
        Long statusId,
        LocalDateTime dueDate
) {}