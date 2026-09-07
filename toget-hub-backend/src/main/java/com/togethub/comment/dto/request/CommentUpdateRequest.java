package com.togethub.comment.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CommentUpdateRequest(
        @NotBlank(message = "댓글 내용을 입력해 주세요.")
        String content
) {
}
