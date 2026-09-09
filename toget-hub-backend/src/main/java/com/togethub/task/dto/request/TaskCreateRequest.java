package com.togethub.task.dto.request;

import java.time.LocalDate;

public record TaskCreateRequest(
        Long assigneeId,
        String title,
        String description,
        Long statusId,
        LocalDate dueDate
) {}