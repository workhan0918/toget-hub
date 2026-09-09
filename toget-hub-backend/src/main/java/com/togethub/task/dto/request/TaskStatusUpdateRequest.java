package com.togethub.task.dto.request;

public record TaskStatusUpdateRequest(
        Long statusId,
        Integer position
) {}
