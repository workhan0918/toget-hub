package com.togethub.comment.controller;

import com.togethub.comment.dto.request.CommentCreateRequest;
import com.togethub.comment.dto.request.CommentUpdateRequest;
import com.togethub.comment.dto.response.CommentCreateResponse;
import com.togethub.comment.dto.response.CommentUpdateResponse;
import com.togethub.comment.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/tasks/{taskId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    // B-12: 댓글 작성
    @PostMapping
    public ResponseEntity<CommentCreateResponse> createComment(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @RequestBody CommentCreateRequest request,
            @RequestAttribute Long userId
    ) {
        CommentCreateResponse response = commentService.createComment(taskId, request, userId);
        return ResponseEntity.ok(response);
    }

    // B-13: 댓글 수정
    @PutMapping("/api/v1/projects/{projectId}/tasks/{taskId}/comments/{commentId}")
    public ResponseEntity<CommentUpdateResponse> updateComment(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long commentId,
            @RequestBody CommentUpdateRequest request,
            @RequestAttribute Long userId
    ) {
        CommentUpdateResponse response = commentService.updateComment(commentId, request, userId);
        return ResponseEntity.ok(response);
    }

    // B-14: 댓글 삭제
    @DeleteMapping("/api/v1/projects/{projectId}/tasks/{taskId}/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long commentId,
            @RequestAttribute Long userId
    ) {
        commentService.deleteComment(commentId, userId);
        return ResponseEntity.noContent().build(); // 204 No Content
    }
}