package com.togethub.comment.dto.response;

import com.togethub.comment.domain.Comment;

import java.time.LocalDateTime;

public record CommentUpdateResponse(
        Long id,
        String content,
        LocalDateTime updatedAt
) {
    public static CommentUpdateResponse from(Comment comment) {
        return new CommentUpdateResponse(comment.getId(), comment.getContent(), comment.getUpdatedAt());
    }
}
