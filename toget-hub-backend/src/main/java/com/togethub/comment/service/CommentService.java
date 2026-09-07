package com.togethub.comment.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.comment.domain.Comment;
import com.togethub.comment.dto.request.CommentCreateRequest;
import com.togethub.comment.dto.request.CommentUpdateRequest;
import com.togethub.comment.dto.response.CommentCreateResponse;
import com.togethub.comment.dto.response.CommentResponse;
import com.togethub.comment.dto.response.CommentUpdateResponse;
import com.togethub.comment.repository.CommentRepository;
import com.togethub.common.exception.CustomException;
import com.togethub.project.domain.Project;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.task.domain.Task;
import com.togethub.task.repository.TaskRepository;
import com.togethub.workspaces.repository.WorkspaceMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {

    private final CommentRepository commentRepository;
    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;

    @Transactional
    public CommentCreateResponse createComment(
            Long projectId,
            Long taskId,
            CommentCreateRequest request,
            String requesterEmail
    ) {
        User requester = getRequester(requesterEmail);
        Project project = getProject(projectId);
        Task task = getTaskInProject(taskId, projectId);
        requireWorkspaceMember(project, requester);

        Comment parent = getParent(request.parentId(), taskId);
        Comment saved = commentRepository.save(new Comment(task, requester, parent, request.content()));

        return CommentCreateResponse.from(saved);
    }

    public List<CommentResponse> getComments(Long projectId, Long taskId, String requesterEmail) {
        User requester = getRequester(requesterEmail);
        Project project = getProject(projectId);
        getTaskInProject(taskId, projectId);
        requireWorkspaceMember(project, requester);

        return commentRepository.findAllWithAuthorAndParentByTaskId(taskId)
                .stream()
                .map(CommentResponse::from)
                .toList();
    }

    @Transactional
    public CommentUpdateResponse updateComment(
            Long projectId,
            Long taskId,
            Long commentId,
            CommentUpdateRequest request,
            String requesterEmail
    ) {
        User requester = getRequester(requesterEmail);
        Project project = getProject(projectId);
        getTaskInProject(taskId, projectId);
        requireWorkspaceMember(project, requester);

        Comment comment = getCommentInTask(commentId, taskId);
        if (comment.isDeleted()) {
            throw new CustomException(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다.");
        }
        if (!comment.getUser().getId().equals(requester.getId())) {
            throw new CustomException(HttpStatus.FORBIDDEN, "본인이 작성한 댓글만 수정할 수 있습니다.");
        }

        comment.updateContent(request.content());
        return CommentUpdateResponse.from(comment);
    }

    @Transactional
    public void deleteComment(
            Long projectId,
            Long taskId,
            Long commentId,
            String requesterEmail
    ) {
        User requester = getRequester(requesterEmail);
        Project project = getProject(projectId);
        getTaskInProject(taskId, projectId);
        requireWorkspaceMember(project, requester);

        Comment comment = getCommentInTask(commentId, taskId);
        if (comment.isDeleted()) {
            throw new CustomException(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다.");
        }

        boolean isAuthor = comment.getUser().getId().equals(requester.getId());
        boolean isOwner = project.getOwner().getId().equals(requester.getId());
        if (!isAuthor && !isOwner) {
            throw new CustomException(HttpStatus.FORBIDDEN, "댓글 작성자 또는 프로젝트 OWNER만 삭제할 수 있습니다.");
        }

        comment.delete();
    }

    private User getRequester(String requesterEmail) {
        return userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new CustomException(HttpStatus.UNAUTHORIZED, "인증된 사용자를 찾을 수 없습니다."));
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "프로젝트를 찾을 수 없습니다."));
    }

    private Task getTaskInProject(Long taskId, Long projectId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "태스크를 찾을 수 없습니다."));

        if (!task.getProjectId().equals(projectId)) {
            throw new CustomException(HttpStatus.NOT_FOUND, "해당 프로젝트에서 태스크를 찾을 수 없습니다.");
        }
        return task;
    }

    private Comment getParent(Long parentId, Long taskId) {
        if (parentId == null) {
            return null;
        }

        Comment parent = getCommentInTask(parentId, taskId);
        if (parent.isDeleted()) {
            throw new CustomException(HttpStatus.CONFLICT, "삭제된 댓글에는 답글을 작성할 수 없습니다.");
        }
        return parent;
    }

    private Comment getCommentInTask(Long commentId, Long taskId) {
        return commentRepository.findByIdAndTaskId(commentId, taskId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "해당 태스크에서 댓글을 찾을 수 없습니다."));
    }

    private void requireWorkspaceMember(Project project, User requester) {
        Long workspaceId = project.getWorkspace().getId();
        if (!workspaceMemberRepository.existsByWorkspacesIdAndUserId(workspaceId, requester.getId())) {
            throw new CustomException(HttpStatus.FORBIDDEN, "워크스페이스 멤버만 댓글을 이용할 수 있습니다.");
        }
    }
}
