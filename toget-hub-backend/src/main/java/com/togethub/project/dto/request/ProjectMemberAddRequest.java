package com.togethub.project.dto.request;

import jakarta.validation.constraints.NotNull;

public record ProjectMemberAddRequest(
        @NotNull(message = "추가할 사용자 ID는 필수입니다.")
        Long userId
) {
}
