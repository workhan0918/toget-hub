package com.togethub.label.dto.response;

import com.togethub.label.domain.Label;
import com.togethub.label.domain.LabelColor;

import java.time.LocalDateTime;

public record LabelResponse(
        Long id,
        Long projectId,
        String name,
        LabelColor color,
        String colorHex,
        LocalDateTime createdAt
) {
    public static LabelResponse from(Label label) {
        return new LabelResponse(
                label.getId(),
                label.getProject().getId(),
                label.getName(),
                label.getColor(),
                label.getColor().getHexCode(),
                label.getCreatedAt()
        );
    }
}
