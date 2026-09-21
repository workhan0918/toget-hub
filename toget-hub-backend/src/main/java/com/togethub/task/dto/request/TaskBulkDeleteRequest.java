package com.togethub.task.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record TaskBulkDeleteRequest(
        @NotEmpty(message = "삭제할 태스크 ID는 1개 이상이어야 합니다.")
        List<
                @NotNull(message = "태스크 ID는 필수입니다.")
                @Positive(message = "태스크 ID는 양수여야 합니다.")
                Long> taskIds
) {
}
