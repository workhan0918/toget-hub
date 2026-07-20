package com.togethub.comment.dto.response;

import com.togethub.comment.domain.Comment;
import java.time.LocalDateTime;

public record CommentResponse(
        Long id,
        Long taskId,
        Long userId,
        Long parentId,
        String content,
        boolean isDeleted,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public CommentResponse(Comment comment) {
        this(
                comment.getId(),
                comment.getTaskId(),
                comment.getUserId(),
                comment.getParentId(),
                comment.isDeleted() ? "삭제된 댓글입니다." : comment.getContent(),
                comment.isDeleted(),
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }
}