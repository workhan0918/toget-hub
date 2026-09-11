package com.togethub.task.dto.request;

import jakarta.validation.constraints.PositiveOrZero;

public record TaskStatusUpdateRequest(
        Long statusId,
        @PositiveOrZero(message = "position은 0 이상이어야 합니다.")
        Integer position
) {}
