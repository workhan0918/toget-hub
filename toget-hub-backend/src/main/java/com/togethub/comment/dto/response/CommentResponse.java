package com.togethub.comment.dto.response;

import com.togethub.comment.domain.Comment;

import java.time.LocalDateTime;

public record CommentResponse(
        Long id,
        Long parentId,
        String content,
        Long authorId,
        String author,
        boolean deleted,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    private static final String DELETED_CONTENT = "삭제된 댓글입니다.";

    public static CommentResponse from(Comment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getParent() == null ? null : comment.getParent().getId(),
                comment.isDeleted() ? DELETED_CONTENT : comment.getContent(),
                comment.getUser().getId(),
                comment.getUser().getName(),
                comment.isDeleted(),
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }
}
