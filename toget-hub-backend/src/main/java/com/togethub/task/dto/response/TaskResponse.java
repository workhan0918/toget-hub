package com.togethub.task.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.togethub.task.domain.Task;
import lombok.Builder;

import java.time.LocalDate;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TaskResponse(
        Long id,          // 실제 DB PK
        Long sequence,    // 화면 출력용 순번 (1, 2, 3...)
        Long projectId,
        Long creatorId,
        Long assigneeId,
        String title,
        String description,
        Long statusId,

        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "Asia/Seoul")
        LocalDate dueDate,

        Integer position // 칸반 보드 카드 순서
) {
    // 단건 조회용
    public static TaskResponse from(Task task) {
        return TaskResponse.builder()
                .id(task.getId())
                .projectId(task.getProjectId())
                .creatorId(task.getCreatorId())
                .assigneeId(task.getAssigneeId())
                .title(task.getTitle())
                .description(task.getDescription())
                .statusId(task.getStatusId())
                .dueDate(task.getDueDate())
                .position(task.getPosition())
                .build();
    }

    // 목록 조회용 (순번 포함)
    public static TaskResponse of(Task task, Long sequence) {
        return TaskResponse.builder()
                .id(task.getId())
                .sequence(sequence)
                .projectId(task.getProjectId())
                .creatorId(task.getCreatorId())
                .assigneeId(task.getAssigneeId())
                .title(task.getTitle())
                .description(task.getDescription())
                .statusId(task.getStatusId())
                .dueDate(task.getDueDate())
                .position(task.getPosition())
                .build();
    }
}