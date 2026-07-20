package com.togethub.comment.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.comment.domain.Comment;
import com.togethub.comment.dto.request.CommentCreateRequest;
import com.togethub.comment.dto.request.CommentUpdateRequest;
import com.togethub.comment.dto.response.CommentCreateResponse;
import com.togethub.comment.dto.response.CommentUpdateResponse;
import com.togethub.comment.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {

    private final CommentRepository commentRepository;
    private final UserRepository userRepository;

    // 댓글 작성 (B-12)
    @Transactional
    public CommentCreateResponse createComment(Long taskId, CommentCreateRequest request, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 유저입니다."));

        Comment comment = Comment.builder()
                .taskId(taskId)
                .userId(userId)
                .content(request.content())
                .build();

        Comment savedComment = commentRepository.save(comment);

        // 작성자 이름 또는 이메일을 author로 반환
        return CommentCreateResponse.of(savedComment, user.getEmail());
    }

    // 댓글 수정 (B-13)
    @Transactional
    public CommentUpdateResponse updateComment(Long commentId, CommentUpdateRequest request, Long userId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 댓글입니다."));

        if (!comment.getUserId().equals(userId)) {
            throw new IllegalArgumentException("수정 권한이 없습니다.");
        }

        comment.updateContent(request.content());
        return CommentUpdateResponse.from(comment);
    }

    // 댓글 삭제 (B-14)
    @Transactional
    public void deleteComment(Long commentId, Long userId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 댓글입니다."));

        if (!comment.getUserId().equals(userId)) {
            throw new IllegalArgumentException("삭제 권한이 없습니다.");
        }

        comment.delete();
    }
}