package com.togethub.comment.controller;


import com.togethub.comment.dto.request.CommentRequest;
import com.togethub.comment.dto.response.CommentResponse;
import com.togethub.comment.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    // 댓글 생성
    @PostMapping
    public ResponseEntity<CommentResponse> createComment(
            @RequestBody CommentRequest request,
            @RequestAttribute Long userId // 토큰 필터 등에서 저장한 유저 ID 예시
    ) {
        CommentResponse response = commentService.createComment(request, userId);
        return ResponseEntity.ok(response);
    }

    // 특정 태스크의 댓글 조회
    @GetMapping("/task/{taskId}")
    public ResponseEntity<List<CommentResponse>> getComments(@PathVariable Long taskId) {
        List<CommentResponse> responses = commentService.getCommentsByTask(taskId);
        return ResponseEntity.ok(responses);
    }

    // 댓글 수정
    @PutMapping("/{commentId}")
    public ResponseEntity<CommentResponse> updateComment(
            @PathVariable Long commentId,
            @RequestBody CommentRequest request,
            @RequestAttribute Long userId
    ) {
        CommentResponse response = commentService.updateComment(commentId, request, userId);
        return ResponseEntity.ok(response);
    }

    // 댓글 삭제
    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long commentId,
            @RequestAttribute Long userId
    ) {
        commentService.deleteComment(commentId, userId);
        return ResponseEntity.noContent().build();
    }
}
