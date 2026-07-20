package com.togethub.comment.dto.response;

import com.togethub.comment.domain.Comment;
import java.time.LocalDateTime;

public record CommentCreateResponse(
        Long id,
        String content,
        String author,
        LocalDateTime createdAt
) {
}