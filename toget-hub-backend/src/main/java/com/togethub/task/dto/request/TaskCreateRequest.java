package com.togethub.task.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record TaskCreateRequest(
        Long assigneeId,
        @NotBlank(message = "title은 필수입니다.")
        @Size(max = 300, message = "title은 300자를 초과할 수 없습니다.")
        String title,
        String description,
        Long statusId,
        LocalDate dueDate,
        @Size(max = 20, message = "라벨은 최대 20개까지 지정할 수 있습니다.")
        List<@NotNull @Positive Long> labelIds
) {
    public TaskCreateRequest(
            Long assigneeId,
            String title,
            String description,
            Long statusId,
            LocalDate dueDate
    ) {
        this(assigneeId, title, description, statusId, dueDate, List.of());
    }
}
