package com.togethub.task.dto.request;

import jakarta.validation.constraints.PositiveOrZero;

// statusId(숫자) 또는 status(상태 이름 / TODO·IN_PROGRESS·DONE) 중 하나로 상태를 지정한다. 둘 다 오면 statusId가 우선.
public record TaskStatusUpdateRequest(
        Long statusId,
        String status,
        @PositiveOrZero(message = "position은 0 이상이어야 합니다.")
        Integer position
) {}
