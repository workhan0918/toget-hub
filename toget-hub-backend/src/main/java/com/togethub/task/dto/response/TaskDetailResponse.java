package com.togethub.task.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.togethub.comment.dto.response.CommentResponse;
import com.togethub.task.domain.Task;
import lombok.Builder;

import java.time.LocalDate;
import java.util.List;

@Builder
public record TaskDetailResponse(
        Long id,
        Long projectId,
        Long creatorId,
        Long assigneeId,
        String title,
        String description,
        Long statusId,

        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "Asia/Seoul")
        LocalDate dueDate,

        Integer position, // 칸반 보드 카드 순서

        List<TaskLabelResponse> labels,

        List<CommentResponse> comments
) {
    public static TaskDetailResponse of(Task task, List<CommentResponse> comments) {
        return TaskDetailResponse.builder()
                .id(task.getId())
                .projectId(task.getProjectId())
                .creatorId(task.getCreatorId())
                .assigneeId(task.getAssigneeId())
                .title(task.getTitle())
                .description(task.getDescription())
                .statusId(task.getStatusId())
                .dueDate(task.getDueDate())
                .position(task.getPosition())
                .labels(task.getLabels() == null ? List.of() : task.getLabels().stream()
                        .map(TaskLabelResponse::from)
                        .sorted(java.util.Comparator.comparing(TaskLabelResponse::id))
                        .toList())
                .comments(comments)
                .build();
    }
}
