package com.togethub.dashboard.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.togethub.task.domain.Task;

import java.time.LocalDateTime;

public record DueSoonTaskResponse(
        Long taskId,
        String title,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Seoul")
        LocalDateTime dueDate
) {
    public static DueSoonTaskResponse from(Task task) {
        return new DueSoonTaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDueDate()
        );
    }
}
