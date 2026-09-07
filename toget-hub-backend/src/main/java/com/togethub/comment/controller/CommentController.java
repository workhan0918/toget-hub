package com.togethub.comment.controller;

import com.togethub.comment.dto.request.CommentCreateRequest;
import com.togethub.comment.dto.request.CommentUpdateRequest;
import com.togethub.comment.dto.response.CommentCreateResponse;
import com.togethub.comment.dto.response.CommentResponse;
import com.togethub.comment.dto.response.CommentUpdateResponse;
import com.togethub.comment.service.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/tasks/{taskId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @PostMapping
    public ResponseEntity<CommentCreateResponse> createComment(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @Valid @RequestBody CommentCreateRequest request,
            Authentication authentication
    ) {
        CommentCreateResponse response = commentService.createComment(
                projectId, taskId, request, authentication.getName()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<CommentResponse>> getComments(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(commentService.getComments(projectId, taskId, authentication.getName()));
    }

    @PutMapping("/{commentId}")
    public ResponseEntity<CommentUpdateResponse> updateComment(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long commentId,
            @Valid @RequestBody CommentUpdateRequest request,
            Authentication authentication
    ) {
        CommentUpdateResponse response = commentService.updateComment(
                projectId, taskId, commentId, request, authentication.getName()
        );
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long commentId,
            Authentication authentication
    ) {
        commentService.deleteComment(projectId, taskId, commentId, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
