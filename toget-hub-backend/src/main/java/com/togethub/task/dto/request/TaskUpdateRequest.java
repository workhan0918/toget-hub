package com.togethub.task.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TaskUpdateRequest(
        @NotBlank(message = "title은 필수입니다.")
        @Size(max = 300, message = "title은 300자를 초과할 수 없습니다.")
        String title,
        String description,
        Long assigneeId,
        Long statusId,
        LocalDate dueDate
) {}