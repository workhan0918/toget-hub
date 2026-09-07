package com.togethub.comment.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.comment.domain.Comment;
import com.togethub.comment.dto.request.CommentCreateRequest;
import com.togethub.comment.dto.request.CommentUpdateRequest;
import com.togethub.comment.dto.response.CommentCreateResponse;
import com.togethub.comment.repository.CommentRepository;
import com.togethub.common.exception.CustomException;
import com.togethub.project.domain.Project;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.task.domain.Task;
import com.togethub.task.repository.TaskRepository;
import com.togethub.workspaces.domain.Workspaces;
import com.togethub.workspaces.repository.WorkspaceMemberRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;

    @InjectMocks
    private CommentService commentService;

    @Test
    @DisplayName("워크스페이스 멤버는 태스크에 댓글을 작성할 수 있다")
    void createCommentByWorkspaceMember() {
        User requester = mock(User.class);
        Project project = mockProject(100L, requester);
        Task task = mock(Task.class);

        when(requester.getId()).thenReturn(1L);
        when(requester.getName()).thenReturn("댓글 작성자");
        when(task.getProjectId()).thenReturn(100L);
        when(userRepository.findByEmail("member@test.com")).thenReturn(Optional.of(requester));
        when(projectRepository.findById(100L)).thenReturn(Optional.of(project));
        when(taskRepository.findById(200L)).thenReturn(Optional.of(task));
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 1L)).thenReturn(true);
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CommentCreateResponse response = commentService.createComment(
                100L, 200L, new CommentCreateRequest("새 댓글", null), "member@test.com"
        );

        assertEquals("새 댓글", response.content());
        assertEquals("댓글 작성자", response.author());
        verify(commentRepository).save(any(Comment.class));
    }

    @Test
    @DisplayName("URL의 projectId와 태스크의 projectId가 다르면 댓글을 작성할 수 없다")
    void rejectTaskFromAnotherProject() {
        User requester = mock(User.class);
        Project project = mockProject(100L, requester);
        Task task = mock(Task.class);

        when(userRepository.findByEmail("member@test.com")).thenReturn(Optional.of(requester));
        when(projectRepository.findById(100L)).thenReturn(Optional.of(project));
        when(taskRepository.findById(200L)).thenReturn(Optional.of(task));
        when(task.getProjectId()).thenReturn(999L);

        CustomException exception = assertThrows(CustomException.class, () ->
                commentService.createComment(
                        100L, 200L, new CommentCreateRequest("새 댓글", null), "member@test.com"
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("다른 사람이 작성한 댓글은 수정할 수 없다")
    void rejectUpdateByAnotherMember() {
        User requester = mock(User.class);
        User author = mock(User.class);
        Project project = mockProject(100L, requester);
        Task task = mock(Task.class);
        Comment comment = mock(Comment.class);

        when(requester.getId()).thenReturn(1L);
        when(author.getId()).thenReturn(2L);
        when(task.getProjectId()).thenReturn(100L);
        when(comment.getUser()).thenReturn(author);
        when(userRepository.findByEmail("member@test.com")).thenReturn(Optional.of(requester));
        when(projectRepository.findById(100L)).thenReturn(Optional.of(project));
        when(taskRepository.findById(200L)).thenReturn(Optional.of(task));
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 1L)).thenReturn(true);
        when(commentRepository.findByIdAndTaskId(300L, 200L)).thenReturn(Optional.of(comment));

        CustomException exception = assertThrows(CustomException.class, () ->
                commentService.updateComment(
                        100L, 200L, 300L, new CommentUpdateRequest("수정"), "member@test.com"
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
    }

    @Test
    @DisplayName("프로젝트 OWNER는 다른 멤버의 댓글을 소프트 삭제할 수 있다")
    void deleteByProjectOwner() {
        User owner = mock(User.class);
        User author = mock(User.class);
        Project project = mockProject(100L, owner);
        Task task = mock(Task.class);
        Comment comment = new Comment(task, author, null, "삭제할 댓글");

        when(owner.getId()).thenReturn(1L);
        when(author.getId()).thenReturn(2L);
        when(task.getProjectId()).thenReturn(100L);
        when(userRepository.findByEmail("owner@test.com")).thenReturn(Optional.of(owner));
        when(projectRepository.findById(100L)).thenReturn(Optional.of(project));
        when(taskRepository.findById(200L)).thenReturn(Optional.of(task));
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 1L)).thenReturn(true);
        when(commentRepository.findByIdAndTaskId(300L, 200L)).thenReturn(Optional.of(comment));

        commentService.deleteComment(100L, 200L, 300L, "owner@test.com");

        assertTrue(comment.isDeleted());
    }

    private Project mockProject(Long projectId, User owner) {
        Project project = mock(Project.class);
        Workspaces workspace = mock(Workspaces.class);
        lenient().when(project.getId()).thenReturn(projectId);
        lenient().when(project.getWorkspace()).thenReturn(workspace);
        lenient().when(project.getOwner()).thenReturn(owner);
        lenient().when(workspace.getId()).thenReturn(10L);
        return project;
    }
}
