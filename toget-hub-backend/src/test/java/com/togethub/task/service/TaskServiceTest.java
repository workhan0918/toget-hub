package com.togethub.task.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.comment.repository.CommentRepository;
import com.togethub.common.exception.CustomException;
import com.togethub.label.domain.Label;
import com.togethub.label.domain.LabelColor;
import com.togethub.label.repository.LabelRepository;
import com.togethub.project.domain.Project;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.task.domain.Status;
import com.togethub.task.domain.Task;
import com.togethub.task.dto.request.TaskBulkDeleteRequest;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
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

    @Mock
    private LabelRepository labelRepository;

    @InjectMocks
    private TaskService taskService;

    private User stubUser(String email, Long id) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    @DisplayName("TASK-001 태스크 작성자는 요청 헤더가 아니라 로그인한 사용자로 기록된다")
    void createTaskUsesAuthenticatedUserAsCreator() {
        Long projectId = 100L;
        String email = "member@test.com";
        stubUser(email, 7L);

        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 7L)).thenReturn(true);
        when(statusRepository.findFirstByProjectIdOrderByIdAsc(projectId)).thenReturn(Optional.of(mock(Status.class)));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        taskService.createTask(projectId, email, new TaskCreateRequest(null, "제목", "설명", null, null));

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(captor.capture());
        assertEquals(7L, captor.getValue().getCreatorId());
    }

    @Test
    @DisplayName("TASK-003 존재하지 않는 프로젝트면 태스크를 생성할 수 없다")
    void rejectCreateWhenProjectNotFound() {
        Long projectId = 999L;
        TaskCreateRequest request = new TaskCreateRequest(null, "제목", "설명", null, null);

        when(projectRepository.existsById(projectId)).thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.createTask(projectId, "member@test.com", request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    @DisplayName("TASK-006 프로젝트 비멤버는 태스크를 생성할 수 없다")
    void rejectCreateByNonMember() {
        Long projectId = 100L;
        String email = "outsider@test.com";
        TaskCreateRequest request = new TaskCreateRequest(null, "제목", "설명", null, null);

        stubUser(email, 1L);
        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 1L)).thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.createTask(projectId, email, request)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    @DisplayName("TASK-007 프로젝트 외부 사용자를 담당자로 지정하면 태스크를 생성할 수 없다")
    void rejectCreateWithExternalAssignee() {
        Long projectId = 100L;
        String email = "member@test.com";
        Long outsiderAssigneeId = 2L;
        TaskCreateRequest request = new TaskCreateRequest(outsiderAssigneeId, "제목", "설명", null, null);

        stubUser(email, 1L);
        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 1L)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, outsiderAssigneeId)).thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.createTask(projectId, email, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    @DisplayName("태스크 생성 시 같은 프로젝트의 라벨 여러 개를 연결할 수 있다")
    void createTaskWithLabels() {
        Long projectId = 100L;
        String email = "member@test.com";
        Label firstLabel = mock(Label.class);
        Label secondLabel = mock(Label.class);

        stubUser(email, 7L);
        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 7L)).thenReturn(true);
        when(statusRepository.findFirstByProjectIdOrderByIdAsc(projectId)).thenReturn(Optional.of(mock(Status.class)));
        when(firstLabel.getId()).thenReturn(10L);
        when(secondLabel.getId()).thenReturn(11L);
        when(firstLabel.getColor()).thenReturn(LabelColor.BLUE);
        when(secondLabel.getColor()).thenReturn(LabelColor.GREEN);
        when(labelRepository.findAllInProject(projectId, new java.util.LinkedHashSet<>(List.of(10L, 11L))))
                .thenReturn(List.of(firstLabel, secondLabel));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        taskService.createTask(
                projectId,
                email,
                new TaskCreateRequest(null, "제목", "설명", null, null, List.of(10L, 11L))
        );

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(captor.capture());
        assertEquals(List.of(firstLabel, secondLabel), captor.getValue().getLabels().stream().toList());
    }

    @Test
    @DisplayName("다른 프로젝트 라벨이 포함되면 태스크에 연결할 수 없다")
    void rejectCreateWithLabelOutsideProject() {
        Long projectId = 100L;
        String email = "member@test.com";

        stubUser(email, 7L);
        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 7L)).thenReturn(true);
        when(statusRepository.findFirstByProjectIdOrderByIdAsc(projectId)).thenReturn(Optional.of(mock(Status.class)));
        when(labelRepository.findAllInProject(projectId, new java.util.LinkedHashSet<>(List.of(10L))))
                .thenReturn(List.of());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.createTask(
                        projectId,
                        email,
                        new TaskCreateRequest(null, "제목", "설명", null, null, List.of(10L))
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        verify(taskRepository, never()).save(any(Task.class));
    }

    private void stubProjectReader(Long projectId, String email) {
        Project project = mock(Project.class);
        Workspaces workspace = mock(Workspaces.class);
        User member = mock(User.class);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(member));
        when(member.getId()).thenReturn(1L);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 1L)).thenReturn(true);
        when(project.getWorkspace()).thenReturn(workspace);
        when(workspace.getId()).thenReturn(10L);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 1L)).thenReturn(true);
    }

    @Test
    @DisplayName("TASKL-002 숫자 statusId로 태스크 목록을 필터링할 수 있다")
    void getTasksByProjectFilteredByStatusId() {
        Long projectId = 100L;
        String memberEmail = "member@test.com";
        stubProjectReader(projectId, memberEmail);
        Task task = mock(Task.class);

        when(statusRepository.existsByIdAndProjectId(5L, projectId)).thenReturn(true);
        when(taskRepository.findByProjectIdAndStatusId(projectId, 5L)).thenReturn(List.of(task));

        List<TaskResponse> responses = taskService.getTasksByProject(projectId, "5", memberEmail);

        assertEquals(1, responses.size());
        verify(taskRepository).findByProjectIdAndStatusId(projectId, 5L);
        verify(taskRepository, never()).findByProjectId(projectId);
    }

    @Test
    @DisplayName("TASKL-002 status=TODO 별칭으로 태스크 목록을 필터링할 수 있다")
    void getTasksByProjectFilteredByStatusAlias() {
        Long projectId = 100L;
        String memberEmail = "member@test.com";
        stubProjectReader(projectId, memberEmail);
        Task task = mock(Task.class);
        Status todo = mock(Status.class);
        when(todo.getId()).thenReturn(5L);

        when(statusRepository.findFirstByProjectIdAndNameOrderByIdAsc(projectId, "해야할 일")).thenReturn(Optional.of(todo));
        when(taskRepository.findByProjectIdAndStatusId(projectId, 5L)).thenReturn(List.of(task));

        List<TaskResponse> responses = taskService.getTasksByProject(projectId, "TODO", memberEmail);

        assertEquals(1, responses.size());
        verify(taskRepository).findByProjectIdAndStatusId(projectId, 5L);
    }

    @Test
    @DisplayName("TASKL-003 정의되지 않은 status 필터면 목록을 조회할 수 없다")
    void rejectListWithInvalidStatusFilter() {
        Long projectId = 100L;
        String memberEmail = "member@test.com";
        stubProjectReader(projectId, memberEmail);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.getTasksByProject(projectId, "INVALID", memberEmail)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        verify(taskRepository, never()).findByProjectId(projectId);
    }

    @Test
    @DisplayName("TASKL-001 status가 비어 있으면 전체 태스크를 조회한다")
    void getTasksByProjectWithBlankStatus() {
        Long projectId = 100L;
        String memberEmail = "member@test.com";
        stubProjectReader(projectId, memberEmail);
        when(taskRepository.findByProjectId(projectId)).thenReturn(List.of(mock(Task.class)));

        List<TaskResponse> responses = taskService.getTasksByProject(projectId, "", memberEmail);

        assertEquals(1, responses.size());
        verify(taskRepository, never()).findByProjectIdAndStatusId(any(), any());
    }

    @Test
    @DisplayName("TASKL-005 태스크 목록에 댓글과 답글 수를 포함한다")
    void getTasksByProjectIncludesCommentAndReplyCount() {
        Long projectId = 100L;
        String memberEmail = "member@test.com";
        stubProjectReader(projectId, memberEmail);

        Task task = mock(Task.class);
        when(task.getId()).thenReturn(42L);
        when(taskRepository.findByProjectId(projectId)).thenReturn(List.of(task));
        when(commentRepository.countByProjectId(projectId)).thenReturn(List.of(new CommentRepository.TaskCommentCount() {
            @Override
            public Long getTaskId() {
                return 42L;
            }

            @Override
            public Long getCommentCount() {
                return 3L;
            }
        }));

        List<TaskResponse> responses = taskService.getTasksByProject(projectId, null, memberEmail);

        assertEquals(3L, responses.get(0).commentCount());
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
        String email = "member@test.com";
        Long outsiderAssigneeId = 2L;

        stubUser(email, 1L);
        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 1L)).thenReturn(true);

        Task task = mock(Task.class);
        when(task.getProjectId()).thenReturn(projectId);
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, outsiderAssigneeId)).thenReturn(false);

        TaskUpdateRequest request = new TaskUpdateRequest("제목", "설명", outsiderAssigneeId, null, null);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.updateTask(projectId, taskId, email, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }

    @Test
    @DisplayName("TASKU-004 존재하지 않는 태스크는 수정할 수 없다")
    void rejectUpdateWhenTaskNotFound() {
        Long projectId = 100L;
        Long taskId = 999L;
        String email = "member@test.com";

        stubUser(email, 1L);
        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 1L)).thenReturn(true);
        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        TaskUpdateRequest request = new TaskUpdateRequest("제목", "설명", null, null, null);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.updateTask(projectId, taskId, email, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("프로젝트 비멤버는 태스크를 수정할 수 없다")
    void rejectUpdateByNonMember() {
        Long projectId = 100L;
        Long taskId = 1L;
        String email = "outsider@test.com";

        stubUser(email, 3L);
        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 3L)).thenReturn(false);

        TaskUpdateRequest request = new TaskUpdateRequest("제목", "설명", null, null, null);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.updateTask(projectId, taskId, email, request)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(taskRepository, never()).findById(taskId);
    }

    @Test
    @DisplayName("TASKS-005 존재하지 않는 태스크는 상태를 변경할 수 없다")
    void rejectChangeStatusWhenTaskNotFound() {
        Long projectId = 100L;
        Long taskId = 999L;
        String email = "member@test.com";

        stubUser(email, 1L);
        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 1L)).thenReturn(true);
        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        TaskStatusUpdateRequest request = new TaskStatusUpdateRequest(2L, null, 0);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.changeStatus(projectId, taskId, email, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("프로젝트 비멤버는 태스크 상태를 변경할 수 없다")
    void rejectChangeStatusByNonMember() {
        Long projectId = 100L;
        Long taskId = 1L;
        String email = "outsider@test.com";

        stubUser(email, 3L);
        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 3L)).thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.changeStatus(projectId, taskId, email, new TaskStatusUpdateRequest(2L, null, 0))
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(taskRepository, never()).findById(taskId);
    }

    private Task stubTaskForStatusChange(Long projectId, Long taskId, String email) {
        stubUser(email, 1L);
        when(projectRepository.existsById(projectId)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 1L)).thenReturn(true);
        Task task = mock(Task.class);
        when(task.getProjectId()).thenReturn(projectId);
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        return task;
    }

    @Test
    @DisplayName("TASKS-001 status 이름(별칭)과 position으로 상태를 변경할 수 있다")
    void changeStatusByStatusAlias() {
        Long projectId = 100L;
        Long taskId = 1L;
        String email = "member@test.com";
        Task task = stubTaskForStatusChange(projectId, taskId, email);
        Status done = mock(Status.class);
        when(done.getId()).thenReturn(7L);
        when(statusRepository.findFirstByProjectIdAndNameOrderByIdAsc(projectId, "완료")).thenReturn(Optional.of(done));

        taskService.changeStatus(projectId, taskId, email, new TaskStatusUpdateRequest(null, "DONE", 2));

        verify(task).changeStatus(7L, 2);
    }

    @Test
    @DisplayName("TASKS-002 정의되지 않은 status 값이면 상태를 변경할 수 없다")
    void rejectChangeStatusWithInvalidStatus() {
        Long projectId = 100L;
        Long taskId = 1L;
        String email = "member@test.com";
        Task task = stubTaskForStatusChange(projectId, taskId, email);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.changeStatus(projectId, taskId, email, new TaskStatusUpdateRequest(null, "INVALID", 0))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        verify(task, never()).changeStatus(any(), any());
    }

    @Test
    @DisplayName("TASKD-004 작성자는 태스크를 삭제할 수 있다")
    void deleteTaskByCreator() {
        Long projectId = 100L;
        Long taskId = 1L;
        Long creatorId = 1L;
        String email = "creator@test.com";

        stubUser(email, creatorId);
        Task task = mock(Task.class);
        when(task.getProjectId()).thenReturn(projectId);
        when(task.getCreatorId()).thenReturn(creatorId);
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));

        taskService.deleteTask(projectId, taskId, email);

        InOrder inOrder = inOrder(commentRepository, taskRepository);
        inOrder.verify(commentRepository).deleteAllByTaskId(taskId);
        inOrder.verify(taskRepository).delete(task);
    }

    @Test
    @DisplayName("TASKD-005 OWNER는 다른 작성자의 태스크를 삭제할 수 있다")
    void deleteTaskByOwner() {
        Long projectId = 100L;
        Long taskId = 1L;
        Long creatorId = 1L;
        Long ownerId = 9L;
        String ownerEmail = "owner@test.com";

        User owner = stubUser(ownerEmail, ownerId);
        Task task = mock(Task.class);
        when(task.getProjectId()).thenReturn(projectId);
        when(task.getCreatorId()).thenReturn(creatorId);
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));

        Project project = mock(Project.class);
        when(project.getOwner()).thenReturn(owner);
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));

        taskService.deleteTask(projectId, taskId, ownerEmail);

        InOrder inOrder = inOrder(commentRepository, taskRepository);
        inOrder.verify(commentRepository).deleteAllByTaskId(taskId);
        inOrder.verify(taskRepository).delete(task);
    }

    @Test
    @DisplayName("TASKD-006 작성자도 OWNER도 아니면 태스크를 삭제할 수 없다")
    void rejectDeleteByNonCreatorNonOwner() {
        Long projectId = 100L;
        Long taskId = 1L;
        Long creatorId = 1L;
        Long ownerId = 9L;
        Long memberId = 2L;
        String memberEmail = "member@test.com";

        stubUser(memberEmail, memberId);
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
                () -> taskService.deleteTask(projectId, taskId, memberEmail)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(commentRepository, never()).deleteAllByTaskId(anyLong());
        verify(taskRepository, never()).delete(any(Task.class));
    }

    @Test
    @DisplayName("TASKDEL-002 존재하지 않는 태스크는 삭제할 수 없다")
    void rejectDeleteWhenTaskNotFound() {
        Long projectId = 100L;
        Long taskId = 999L;
        String email = "member@test.com";

        stubUser(email, 1L);
        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.deleteTask(projectId, taskId, email)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("TASKBULK-001 작성자는 자신이 만든 여러 태스크를 한 번에 삭제할 수 있다")
    void deleteTasksByCreator() {
        Long projectId = 100L;
        Long creatorId = 1L;
        String creatorEmail = "creator@test.com";
        Task firstTask = mock(Task.class);
        Task secondTask = mock(Task.class);
        Project project = mock(Project.class);
        User owner = mock(User.class);
        List<Task> tasks = List.of(firstTask, secondTask);

        stubUser(creatorEmail, creatorId);
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(project.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(9L);
        when(taskRepository.findById(1L)).thenReturn(Optional.of(firstTask));
        when(taskRepository.findById(2L)).thenReturn(Optional.of(secondTask));
        when(firstTask.getProjectId()).thenReturn(projectId);
        when(secondTask.getProjectId()).thenReturn(projectId);
        when(firstTask.getCreatorId()).thenReturn(creatorId);
        when(secondTask.getCreatorId()).thenReturn(creatorId);

        taskService.deleteTasks(
                projectId,
                creatorEmail,
                new TaskBulkDeleteRequest(List.of(1L, 2L))
        );

        InOrder inOrder = inOrder(commentRepository, taskRepository);
        inOrder.verify(commentRepository).deleteAllByTaskIds(List.of(1L, 2L));
        inOrder.verify(taskRepository).deleteAll(tasks);
    }

    @Test
    @DisplayName("TASKBULK-002 프로젝트 OWNER는 다른 작성자의 여러 태스크를 삭제할 수 있다")
    void deleteTasksByProjectOwner() {
        Long projectId = 100L;
        Long ownerId = 9L;
        String ownerEmail = "owner@test.com";
        User owner = stubUser(ownerEmail, ownerId);
        Project project = mock(Project.class);
        Task firstTask = mock(Task.class);
        Task secondTask = mock(Task.class);
        List<Task> tasks = List.of(firstTask, secondTask);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(project.getOwner()).thenReturn(owner);
        when(taskRepository.findById(1L)).thenReturn(Optional.of(firstTask));
        when(taskRepository.findById(2L)).thenReturn(Optional.of(secondTask));
        when(firstTask.getProjectId()).thenReturn(projectId);
        when(secondTask.getProjectId()).thenReturn(projectId);

        taskService.deleteTasks(
                projectId,
                ownerEmail,
                new TaskBulkDeleteRequest(List.of(1L, 2L))
        );

        InOrder inOrder = inOrder(commentRepository, taskRepository);
        inOrder.verify(commentRepository).deleteAllByTaskIds(List.of(1L, 2L));
        inOrder.verify(taskRepository).deleteAll(tasks);
    }

    @Test
    @DisplayName("TASKBULK-003 선택한 태스크 중 하나라도 삭제 권한이 없으면 모두 삭제하지 않는다")
    void rejectDeleteTasksWhenAnyTaskIsUnauthorized() {
        Long projectId = 100L;
        Long requesterId = 1L;
        String requesterEmail = "member@test.com";
        Task ownTask = mock(Task.class);
        Task otherTask = mock(Task.class);
        Project project = mock(Project.class);
        User owner = mock(User.class);

        stubUser(requesterEmail, requesterId);
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(project.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(9L);
        when(taskRepository.findById(1L)).thenReturn(Optional.of(ownTask));
        when(taskRepository.findById(2L)).thenReturn(Optional.of(otherTask));
        when(ownTask.getProjectId()).thenReturn(projectId);
        when(otherTask.getProjectId()).thenReturn(projectId);
        when(ownTask.getCreatorId()).thenReturn(requesterId);
        when(otherTask.getCreatorId()).thenReturn(2L);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.deleteTasks(
                        projectId,
                        requesterEmail,
                        new TaskBulkDeleteRequest(List.of(1L, 2L))
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(commentRepository, never()).deleteAllByTaskIds(any());
        verify(taskRepository, never()).deleteAll(any());
    }

    @Test
    @DisplayName("TASKBULK-004 선택한 태스크 중 하나라도 존재하지 않으면 모두 삭제하지 않는다")
    void rejectDeleteTasksWhenAnyTaskDoesNotExist() {
        Long projectId = 100L;
        String requesterEmail = "owner@test.com";
        User requester = mock(User.class);
        Task existingTask = mock(Task.class);
        Project project = mock(Project.class);

        when(userRepository.findByEmail(requesterEmail)).thenReturn(Optional.of(requester));
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(taskRepository.findById(1L)).thenReturn(Optional.of(existingTask));
        when(taskRepository.findById(999L)).thenReturn(Optional.empty());
        when(existingTask.getProjectId()).thenReturn(projectId);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.deleteTasks(
                        projectId,
                        requesterEmail,
                        new TaskBulkDeleteRequest(List.of(1L, 999L))
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verify(taskRepository, never()).deleteAll(any());
    }

    @Test
    @DisplayName("TASKBULK-005 다른 프로젝트 태스크가 포함되면 모두 삭제하지 않는다")
    void rejectDeleteTasksWhenTaskBelongsToAnotherProject() {
        Long projectId = 100L;
        String requesterEmail = "owner@test.com";
        User requester = mock(User.class);
        Task projectTask = mock(Task.class);
        Task otherProjectTask = mock(Task.class);
        Project project = mock(Project.class);

        when(userRepository.findByEmail(requesterEmail)).thenReturn(Optional.of(requester));
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(taskRepository.findById(1L)).thenReturn(Optional.of(projectTask));
        when(taskRepository.findById(2L)).thenReturn(Optional.of(otherProjectTask));
        when(projectTask.getProjectId()).thenReturn(projectId);
        when(otherProjectTask.getProjectId()).thenReturn(200L);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.deleteTasks(
                        projectId,
                        requesterEmail,
                        new TaskBulkDeleteRequest(List.of(1L, 2L))
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verify(taskRepository, never()).deleteAll(any());
    }

    @Test
    @DisplayName("TASKBULK-006 중복된 태스크 ID가 포함되면 삭제하지 않는다")
    void rejectDeleteTasksWithDuplicateIds() {
        String requesterEmail = "owner@test.com";
        User requester = mock(User.class);
        when(userRepository.findByEmail(requesterEmail)).thenReturn(Optional.of(requester));

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.deleteTasks(
                        100L,
                        requesterEmail,
                        new TaskBulkDeleteRequest(List.of(1L, 1L))
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        verify(taskRepository, never()).deleteAll(any());
    }

    @Test
    @DisplayName("TASKBULK-007 존재하지 않는 프로젝트에서는 다중 삭제할 수 없다")
    void rejectDeleteTasksWhenProjectDoesNotExist() {
        Long projectId = 999L;
        String requesterEmail = "owner@test.com";
        User requester = mock(User.class);

        when(userRepository.findByEmail(requesterEmail)).thenReturn(Optional.of(requester));
        when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> taskService.deleteTasks(
                        projectId,
                        requesterEmail,
                        new TaskBulkDeleteRequest(List.of(1L, 2L))
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verify(taskRepository, never()).deleteAll(any());
    }
}
