package com.togethub.auth.service;

import com.togethub.auth.domain.Comment;
import com.togethub.auth.dto.request.CommentRequest;
import com.togethub.auth.dto.response.CommentResponse;
import com.togethub.auth.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {

    private final CommentRepository commentRepository;

    /**
     * 댓글 및 대댓글 생성
     */
    @Transactional
    public CommentResponse createComment(CommentRequest request, Long userId) {
        Comment comment = Comment.builder()
                .taskId(request.taskId())
                .userId(userId)
                .parentId(request.parentId())
                .content(request.content())
                .build();

        Comment savedComment = commentRepository.save(comment);
        return new CommentResponse(savedComment);
    }


//      특정 태스크의 삭제되지 않은 모든 댓글 목록 조회

    public List<CommentResponse> getCommentsByTask(Long taskId) {
        return commentRepository.findByTaskIdAndIsDeletedFalse(taskId).stream()
                .map(CommentResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * 댓글 수정 (본인 확인 포함)
     */
    @Transactional
    public CommentResponse updateComment(Long commentId, CommentRequest request, Long userId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 댓글입니다."));

        // 댓글 작성자와 현재 로그인 유저 ID 비교
        if (!comment.getUserId().equals(userId)) {
            throw new IllegalArgumentException("댓글을 수정할 권한이 없습니다.");
        }

        // record 형식에 맞춰 request.content() 호출
        comment.updateContent(request.content());
        return new CommentResponse(comment);
    }

    /**
     * 댓글 삭제 - 소프트 딜리트 (본인 확인 포함)
     */
    @Transactional
    public void deleteComment(Long commentId, Long userId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 댓글입니다."));

        // 댓글 작성자와 현재 로그인 유저 ID 비교
        if (!comment.getUserId().equals(userId)) {
            throw new IllegalArgumentException("댓글을 삭제할 권한이 없습니다.");
        }

        // 도메인 엔티티 내부에서 isDeleted = true 로 상태 변경
        comment.delete();
    }
}