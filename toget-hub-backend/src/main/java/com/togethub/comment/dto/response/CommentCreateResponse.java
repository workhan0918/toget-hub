package com.togethub.comment.dto.response;

import com.togethub.comment.domain.Comment;

import java.time.LocalDateTime;

public record CommentCreateResponse(
        Long id,
        Long parentId,
        String content,
        String author,
        LocalDateTime createdAt
) {
    public static CommentCreateResponse from(Comment comment) {
        return new CommentCreateResponse(
                comment.getId(),
                comment.getParent() == null ? null : comment.getParent().getId(),
                comment.getContent(),
                comment.getUser().getName(),
                comment.getCreatedAt()
        );
    }
}
