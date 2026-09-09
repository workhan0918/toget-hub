package com.togethub.task.dto.request;

import java.time.LocalDate;

public record TaskUpdateRequest(
        String title,
        String description,
        Long assigneeId,
        Long statusId,
        LocalDate dueDate
) {}