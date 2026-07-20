package com.togethub.comment.dto.request;

public record CommentRequest(
        Long taskId,
        String content,
        Long parentId
) {}