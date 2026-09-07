package com.togethub.comment.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CommentCreateRequest(
        @NotBlank(message = "댓글 내용을 입력해 주세요.")
        String content,
        Long parentId
) {
}
