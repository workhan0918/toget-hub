package com.togethub.task.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.comment.repository.CommentRepository;
import com.togethub.common.exception.CustomException;
import com.togethub.project.domain.Project;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.task.domain.Task;
import com.togethub.task.dto.request.TaskCreateRequest;
import com.togethub.task.dto.request.TaskStatusUpdateRequest;
import com.togethub.task.dto.request.TaskUpdateRequest;
import com.togethub.task.dto.response.TaskDetailResponse;
import com.togethub.task.dto.response.TaskResponse;
import com.togethub.task.repository.StatusRepository;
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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private StatusRepository statusRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;

    @InjectMocks
    private TaskService taskService;

    @Test
    @DisplayName("TASK-003 존재하지 않는 프로젝트면 태스크를 생성할 수 없다")
    void rejectCreateWhenProjectNotFound() {
        Long projectId = 999L;
        TaskCreateRequest request = new TaskCreateRequest(null, "제목", "설명", null, null);

        when(projectRepository.existsById(projectId)).thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.createTask(projectId, 1L, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    @DisplayName("TASK-006 프로젝트 비멤버는 태스크를 생성할 수 없다")
    void rejectCreateByNonMember() {
        Long projectId = 100L;
        Long creatorId = 1L;
        TaskCreateRequest request = new TaskCreateRequest(null, "제목", "설명", null, null);

        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, creatorId)).thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.createTask(projectId, creatorId, request)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    @DisplayName("TASK-007 프로젝트 외부 사용자를 담당자로 지정하면 태스크를 생성할 수 없다")
    void rejectCreateWithExternalAssignee() {
        Long projectId = 100L;
        Long creatorId = 1L;
        Long outsiderAssigneeId = 2L;
        TaskCreateRequest request = new TaskCreateRequest(outsiderAssigneeId, "제목", "설명", null, null);

        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, creatorId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, outsiderAssigneeId)).thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.createTask(projectId, creatorId, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    @DisplayName("TASKL-002 상태 필터로 태스크 목록을 조회할 수 있다")
    void getTasksByProjectFilteredByStatus() {
        Long projectId = 100L;
        Long statusId = 5L;
        String memberEmail = "member@test.com";

        Project project = mock(Project.class);
        Workspaces workspace = mock(Workspaces.class);
        User member = mock(User.class);
        Task task = mock(Task.class);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(memberEmail)).thenReturn(Optional.of(member));
        when(member.getId()).thenReturn(1L);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 1L)).thenReturn(true);
        when(project.getWorkspace()).thenReturn(workspace);
        when(workspace.getId()).thenReturn(10L);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 1L)).thenReturn(true);
        when(taskRepository.findByProjectIdAndStatusId(projectId, statusId)).thenReturn(List.of(task));

        List<TaskResponse> responses = taskService.getTasksByProject(projectId, statusId, memberEmail);

        assertEquals(1, responses.size());
        verify(taskRepository).findByProjectIdAndStatusId(projectId, statusId);
        verify(taskRepository, never()).findByProjectId(projectId);
    }

    @Test
    @DisplayName("TASKL-004 프로젝트/워크스페이스 어디에도 속하지 않으면 목록을 조회할 수 없다")
    void rejectListByOutsider() {
        Long projectId = 100L;
        String outsiderEmail = "outsider@test.com";

        Project project = mock(Project.class);
        Workspaces workspace = mock(Workspaces.class);
        User outsider = mock(User.class);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(outsiderEmail)).thenReturn(Optional.of(outsider));
        when(outsider.getId()).thenReturn(3L);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 3L)).thenReturn(false);
        when(project.getWorkspace()).thenReturn(workspace);
        when(workspace.getId()).thenReturn(10L);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 3L)).thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.getTasksByProject(projectId, null, outsiderEmail)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
    }

    @Test
    @DisplayName("TASKL-006 존재하지 않는 프로젝트면 목록을 조회할 수 없다")
    void rejectListWhenProjectNotFound() {
        Long projectId = 999L;

        when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.getTasksByProject(projectId, null, "member@test.com")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("TASKD-001 프로젝트 멤버는 태스크 상세를 조회할 수 있다")
    void getTaskByProjectMember() {
        Long projectId = 100L;
        Long taskId = 1L;
        String memberEmail = "member@test.com";

        Project project = mock(Project.class);
        Workspaces workspace = mock(Workspaces.class);
        User member = mock(User.class);
        Task task = mock(Task.class);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(memberEmail)).thenReturn(Optional.of(member));
        when(member.getId()).thenReturn(1L);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 1L)).thenReturn(true);
        when(project.getWorkspace()).thenReturn(workspace);
        when(workspace.getId()).thenReturn(10L);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 1L)).thenReturn(true);
        when(task.getProjectId()).thenReturn(projectId);
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(commentRepository.findAllWithAuthorAndParentByTaskId(taskId)).thenReturn(List.of());

        TaskDetailResponse response = taskService.getTask(projectId, taskId, memberEmail);

        assertEquals(0, response.comments().size());
    }

    @Test
    @DisplayName("TASKD-005 프로젝트/워크스페이스 어디에도 속하지 않으면 상세를 조회할 수 없다")
    void rejectGetTaskByOutsider() {
        Long projectId = 100L;
        Long taskId = 1L;
        String outsiderEmail = "outsider@test.com";

        Project project = mock(Project.class);
        Workspaces workspace = mock(Workspaces.class);
        User outsider = mock(User.class);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(outsiderEmail)).thenReturn(Optional.of(outsider));
        when(outsider.getId()).thenReturn(3L);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 3L)).thenReturn(false);
        when(project.getWorkspace()).thenReturn(workspace);
        when(workspace.getId()).thenReturn(10L);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 3L)).thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.getTask(projectId, taskId, outsiderEmail)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
    }

    @Test
    @DisplayName("TASKD-003 존재하지 않는 태스크면 상세 조회할 수 없다")
    void rejectGetTaskWhenTaskNotFound() {
        Long projectId = 100L;
        Long taskId = 999L;
        String memberEmail = "member@test.com";

        Project project = mock(Project.class);
        Workspaces workspace = mock(Workspaces.class);
        User member = mock(User.class);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(memberEmail)).thenReturn(Optional.of(member));
        when(member.getId()).thenReturn(1L);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 1L)).thenReturn(true);
        when(project.getWorkspace()).thenReturn(workspace);
        when(workspace.getId()).thenReturn(10L);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 1L)).thenReturn(true);
        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.getTask(projectId, taskId, memberEmail)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("TASKD-006 다른 프로젝트 소속 태스크면 상세 조회할 수 없다")
    void rejectGetTaskWhenProjectMismatch() {
        Long projectId = 100L;
        Long taskId = 1L;
        String memberEmail = "member@test.com";

        Project project = mock(Project.class);
        Workspaces workspace = mock(Workspaces.class);
        User member = mock(User.class);
        Task task = mock(Task.class);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(memberEmail)).thenReturn(Optional.of(member));
        when(member.getId()).thenReturn(1L);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 1L)).thenReturn(true);
        when(project.getWorkspace()).thenReturn(workspace);
        when(workspace.getId()).thenReturn(10L);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 1L)).thenReturn(true);
        when(task.getProjectId()).thenReturn(200L);
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.getTask(projectId, taskId, memberEmail)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("TASKU-002 프로젝트 외부 사용자를 담당자로 지정하면 태스크를 수정할 수 없다")
    void rejectUpdateWithExternalAssignee() {
        Long projectId = 100L;
        Long taskId = 1L;
        Long outsiderAssigneeId = 2L;

        Task task = mock(Task.class);
        when(task.getProjectId()).thenReturn(projectId);
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, outsiderAssigneeId)).thenReturn(false);

        TaskUpdateRequest request = new TaskUpdateRequest("제목", "설명", outsiderAssigneeId, null, null);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.updateTask(projectId, taskId, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }

    @Test
    @DisplayName("TASKU-004 존재하지 않는 태스크는 수정할 수 없다")
    void rejectUpdateWhenTaskNotFound() {
        Long projectId = 100L;
        Long taskId = 999L;

        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        TaskUpdateRequest request = new TaskUpdateRequest("제목", "설명", null, null, null);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.updateTask(projectId, taskId, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("TASKS-005 존재하지 않는 태스크는 상태를 변경할 수 없다")
    void rejectChangeStatusWhenTaskNotFound() {
        Long projectId = 100L;
        Long taskId = 999L;

        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        TaskStatusUpdateRequest request = new TaskStatusUpdateRequest(2L, 0);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.changeStatus(projectId, taskId, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("TASKD-004 작성자는 태스크를 삭제할 수 있다")
    void deleteTaskByCreator() {
        Long projectId = 100L;
        Long taskId = 1L;
        Long creatorId = 1L;

        Task task = mock(Task.class);
        when(task.getProjectId()).thenReturn(projectId);
        when(task.getCreatorId()).thenReturn(creatorId);
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));

        taskService.deleteTask(projectId, taskId, creatorId);

        verify(taskRepository).delete(task);
    }

    @Test
    @DisplayName("TASKD-005 OWNER는 다른 작성자의 태스크를 삭제할 수 있다")
    void deleteTaskByOwner() {
        Long projectId = 100L;
        Long taskId = 1L;
        Long creatorId = 1L;
        Long ownerId = 9L;

        Task task = mock(Task.class);
        when(task.getProjectId()).thenReturn(projectId);
        when(task.getCreatorId()).thenReturn(creatorId);
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));

        Project project = mock(Project.class);
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(ownerId);
        when(project.getOwner()).thenReturn(owner);
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));

        taskService.deleteTask(projectId, taskId, ownerId);

        verify(taskRepository).delete(task);
    }

    @Test
    @DisplayName("TASKD-006 작성자도 OWNER도 아니면 태스크를 삭제할 수 없다")
    void rejectDeleteByNonCreatorNonOwner() {
        Long projectId = 100L;
        Long taskId = 1L;
        Long creatorId = 1L;
        Long ownerId = 9L;
        Long memberId = 2L;

        Task task = mock(Task.class);
        when(task.getProjectId()).thenReturn(projectId);
        when(task.getCreatorId()).thenReturn(creatorId);
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));

        Project project = mock(Project.class);
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(ownerId);
        when(project.getOwner()).thenReturn(owner);
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.deleteTask(projectId, taskId, memberId)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(taskRepository, never()).delete(any(Task.class));
    }

    @Test
    @DisplayName("TASKDEL-002 존재하지 않는 태스크는 삭제할 수 없다")
    void rejectDeleteWhenTaskNotFound() {
        Long projectId = 100L;
        Long taskId = 999L;

        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.deleteTask(projectId, taskId, 1L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }
}
