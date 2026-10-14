package com.togethub.task.dto.response;

import com.togethub.label.domain.Label;
import com.togethub.label.domain.LabelColor;

public record TaskLabelResponse(
        Long id,
        String name,
        LabelColor color,
        String colorHex
) {
    public static TaskLabelResponse from(Label label) {
        return new TaskLabelResponse(
                label.getId(),
                label.getName(),
                label.getColor(),
                label.getColor().getHexCode()
        );
    }
}
