package com.togethub.auth.dto.request;

public record CommentRequest(
        Long taskId,
        String content,
        Long parentId
) {}