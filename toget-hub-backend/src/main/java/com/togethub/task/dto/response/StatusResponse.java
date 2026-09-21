package com.togethub.task.dto.response;

import com.togethub.task.domain.Status;

public record StatusResponse(
        Long id,
        String name,
        String colorCode,
        boolean systemDefault,
        int position
) {
    public static StatusResponse from(Status status) {
        return new StatusResponse(
                status.getId(),
                status.getName(),
                status.getColorCode(),
                status.isSystemDefault(),
                status.getPosition()
        );
    }
}
