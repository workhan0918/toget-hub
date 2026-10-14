package com.togethub.project.controller;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.comment.repository.CommentRepository;
import com.togethub.common.domain.MemberRole;
import com.togethub.common.exception.CustomException;
import com.togethub.label.domain.Label;
import com.togethub.label.repository.LabelRepository;
import com.togethub.project.domain.Project;
import com.togethub.project.domain.ProjectMember;
import com.togethub.project.dto.request.ProjectCreateRequest;
import com.togethub.project.dto.request.ProjectUpdateRequest;
import com.togethub.project.dto.response.ProjectResponse;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.project.service.ProjectService;
import com.togethub.task.domain.Status;
import com.togethub.task.domain.Task;
import com.togethub.task.repository.StatusRepository;
import com.togethub.task.repository.TaskRepository;
import com.togethub.workspaces.domain.Workspaces;
import com.togethub.workspaces.repository.WorkspaceMemberRepository;
import com.togethub.workspaces.repository.WorkspaceRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectControllerTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;

    @Mock
    private StatusRepository statusRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private LabelRepository labelRepository;

    @InjectMocks
    private ProjectService projectService;

    @Test
    @DisplayName("PROJ-01 프로젝트를 생성하고 생성자를 OWNER로 등록한다.")
    void create() {
        // given
        Long workspaceId = 10L;
        String ownerEmail = "owner@test.com";

        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);

        when(workspaceRepository.findById(workspaceId))
                .thenReturn(Optional.of(workspace));
        when(userRepository.findByEmail(ownerEmail))
                .thenReturn(Optional.of(owner));

        when(workspace.getId()).thenReturn(1L);
        when(workspace.getOwner()).thenReturn(owner);

        when(owner.getId()).thenReturn(1L);
        when(owner.getEmail()).thenReturn(ownerEmail);
        when(owner.getName()).thenReturn("소유자");

        when(projectRepository.save(any(Project.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProjectCreateRequest request =
                new ProjectCreateRequest("일본 취업 준비", "포트폴리오 프로젝트");

        // when
        ProjectResponse response =
                projectService.create(workspaceId, ownerEmail, request);
        // then
        ArgumentCaptor<Project> projectCaptor =
                ArgumentCaptor.forClass(Project.class);

        verify(projectRepository).save(projectCaptor.capture());

        Project savedProject = projectCaptor.getValue();

        assertEquals("일본 취업 준비", savedProject.getName());
        assertEquals("포트폴리오 프로젝트", savedProject.getDescription());
        assertSame(workspace, savedProject.getWorkspace());
        assertSame(owner, savedProject.getOwner());

        assertEquals("일본 취업 준비", response.name());

        // OWNER 등록 검증
        ArgumentCaptor<ProjectMember> memberCaptor =
                ArgumentCaptor.forClass(ProjectMember.class);

        verify(projectMemberRepository).save(memberCaptor.capture());

        ProjectMember savedMember = memberCaptor.getValue();

        assertSame(savedProject, savedMember.getProject());
        assertSame(owner, savedMember.getUser());
        assertEquals(MemberRole.OWNER, savedMember.getRole());

        // 기본 상태 3개 검증

        ArgumentCaptor<Status> statusCaptor =
                ArgumentCaptor.forClass(Status.class);

        verify(statusRepository, times(3))
                .save(statusCaptor.capture());

        List<Status> statues = statusCaptor.getAllValues();

        assertEquals(
                List.of("해야할 일", "진행중", "완료"),
                statues.stream().map(Status::getName).toList()
        );

        assertEquals(
                List.of(0, 1, 2),
                statues.stream().map(Status::getPosition).toList()
        );
    }

    @Test
    @DisplayName("PROJ-02 프로젝트 OWNER는 이름과 설명을 수정할 수 있다")
    void updateProjectByOwner() {
        // given
        Long projectId = 100L;
        String ownerEmail = "owner@test.com";

        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);
        Project project =
                new Project(workspace, "수정 전", "수정 전 설명", owner);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));
        when(userRepository.findByEmail(ownerEmail))
                .thenReturn(Optional.of(owner));

        when(owner.getId()).thenReturn(1L);
        when(owner.getName()).thenReturn("소유자");
        when(workspace.getId()).thenReturn(10L);

        ProjectUpdateRequest request =
                new ProjectUpdateRequest("수정 후", "수정 후 설명");

        // when
        ProjectResponse response =
                projectService.update(projectId, ownerEmail, request);

        // then
        assertEquals("수정 후", project.getName());
        assertEquals("수정 후 설명", project.getDescription());

        assertEquals("수정 후", response.name());
        assertEquals("수정 후 설명", response.description());

        verify(projectRepository, never()).save(any(Project.class));
    }

    @Test
    @DisplayName("PROJ-02 프로젝트 OWNER가 아니면 수정할 수 없다")
    void rejectUpdateByMember(){
        // given
        Long projectId = 100L;
        String memberEmail = "member@test.com";

        User owner = mock(User.class);
        User member = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);

        Project project =
                new Project(workspace, "기존 이름", "기존 설명", owner);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));
        when(userRepository.findByEmail(memberEmail))
                .thenReturn(Optional.of(member));

        when(owner.getId()).thenReturn(1L);
        when(member.getId()).thenReturn(2L);

        ProjectUpdateRequest request =
                new ProjectUpdateRequest("이거 이름인데 나 주인 아니다", "이거 설명인데 나 주인 아니다");

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> projectService.update(
                        projectId,
                        memberEmail,
                        request
                )
        );

        // then
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        assertEquals("기존 이름", project.getName());
        assertEquals("기존 설명", project.getDescription());
    }

    @Test
    @DisplayName("PROJ-03 OWNER가 프로젝트를 삭제하면 하위 데이터를 순서대로 삭제한다")
    void deleteProjectByOwner() {
        // given
        Long projectId = 100L;
        String ownerEmail = "owner@test.com";

        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);
        Project project =
                new Project(workspace, "삭제할 프로젝트", "설명", owner);

        Task task = mock(Task.class);
        Label label = mock(Label.class);
        Status status = mock(Status.class);
        ProjectMember member = mock(ProjectMember.class);

        List<Task> tasks = List.of(task);
        List<Label> labels = List.of(label);
        List<Status> statuses = List.of(status);
        List<ProjectMember> members = List.of(member);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));
        when(userRepository.findByEmail(ownerEmail))
                .thenReturn(Optional.of(owner));
        when(owner.getId()).thenReturn(1L);

        when(taskRepository.findByProjectId(projectId))
                .thenReturn(tasks);
        when(labelRepository.findByProjectIdOrderByIdAsc(projectId))
                .thenReturn(labels);
        when(statusRepository.findByProjectIdOrderByPosition(projectId))
                .thenReturn(statuses);
        when(projectMemberRepository.findByProjectId(projectId))
                .thenReturn(members);

        // when
        projectService.delete(projectId, ownerEmail);

        // then
        InOrder inOrder = inOrder(
                commentRepository,
                taskRepository,
                labelRepository,
                statusRepository,
                projectMemberRepository,
                projectRepository
        );

        inOrder.verify(commentRepository)
                .deleteAllByProjectId(projectId);

        inOrder.verify(taskRepository)
                .findByProjectId(projectId);
        inOrder.verify(taskRepository)
                .deleteAll(tasks);
        inOrder.verify(taskRepository).flush();

        inOrder.verify(labelRepository)
                .findByProjectIdOrderByIdAsc(projectId);
        inOrder.verify(labelRepository)
                .deleteAll(labels);
        inOrder.verify(labelRepository).flush();

        inOrder.verify(statusRepository)
                .findByProjectIdOrderByPosition(projectId);
        inOrder.verify(statusRepository)
                .deleteAll(statuses);

        inOrder.verify(projectMemberRepository)
                .findByProjectId(projectId);
        inOrder.verify(projectMemberRepository)
                .deleteAll(members);

        inOrder.verify(projectRepository)
                .delete(project);
    }

    @Test
    @DisplayName("프로젝트 멤버는 프로젝트 상세를 조회할 수 있다")
    void getProjectDetailByMember() {
        // given
        Long projectId = 100L;
        String memberEmail = "member@test.com";

        User owner = mock(User.class);
        User member = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);
        Project project =
                new Project(workspace, "조회 프로젝트", "조회 설명", owner);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));
        when(userRepository.findByEmail(memberEmail))
                .thenReturn(Optional.of(member));

        when(member.getId()).thenReturn(2L);
        when(projectMemberRepository.existsByProjectIdAndUserId(
                projectId,
                2L
        )).thenReturn(true);

        when(workspace.getId()).thenReturn(10L);
        when(owner.getId()).thenReturn(1L);
        when(owner.getName()).thenReturn("소유자");

        // when
        ProjectResponse response =
                projectService.getDetail(projectId, memberEmail);

        // then
        assertEquals("조회 프로젝트", response.name());
        assertEquals("조회 설명", response.description());
    }

    @Test
    @DisplayName("프로젝트 멤버가 아니면 상세를 조회할 수 없다")
    void rejectDetailReadByNonMember() {
        // given
        Long projectId = 100L;
        String outsiderEmail = "outsider@test.com";

        User owner = mock(User.class);
        User outsider = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);
        Project project =
                new Project(workspace, "비공개 프로젝트", "설명", owner);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));
        when(userRepository.findByEmail(outsiderEmail))
                .thenReturn(Optional.of(outsider));
        when(outsider.getId()).thenReturn(3L);

        when(projectMemberRepository.existsByProjectIdAndUserId(
                projectId,
                3L
        )).thenReturn(false);

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> projectService.getDetail(
                        projectId,
                        outsiderEmail
                )
        );

        // then
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
    }

    @Test
    @DisplayName("PROJ-05 워크스페이스 멤버는 프로젝트 목록을 조회할 수 있다")
    void getProjectsByWorkspaceMember() {
        Long workspaceId = 10L;
        String memberEmail = "member@test.com";
        User member = mock(User.class);
        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);
        Project project = new Project(workspace, "프로젝트", "설명", owner);

        when(userRepository.findByEmail(memberEmail)).thenReturn(Optional.of(member));
        when(member.getId()).thenReturn(2L);
        when(workspaceRepository.findById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspace.getId()).thenReturn(workspaceId);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(workspaceId, 2L))
                .thenReturn(true);
        when(projectRepository.findByWorkspaceId(workspaceId)).thenReturn(List.of(project));
        when(owner.getId()).thenReturn(1L);
        when(owner.getName()).thenReturn("소유자");

        List<ProjectResponse> response = projectService.getByWorkspace(workspaceId, memberEmail);

        assertEquals(1, response.size());
        assertEquals("프로젝트", response.get(0).name());
        verify(projectRepository).findByWorkspaceId(workspaceId);
    }

    @Test
    @DisplayName("PROJ-08 워크스페이스 비멤버는 프로젝트 목록을 조회할 수 없다")
    void rejectProjectListByNonWorkspaceMember() {
        Long workspaceId = 10L;
        String outsiderEmail = "outsider@test.com";
        User outsider = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);

        when(userRepository.findByEmail(outsiderEmail)).thenReturn(Optional.of(outsider));
        when(outsider.getId()).thenReturn(3L);
        when(workspaceRepository.findById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(workspaceId, 3L))
                .thenReturn(false);

        CustomException exception = assertThrows(CustomException.class,
                () -> projectService.getByWorkspace(workspaceId, outsiderEmail));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(projectRepository, never()).findByWorkspaceId(any());
    }

    @Test
    @DisplayName("PROJ-07 워크스페이스 MEMBER는 프로젝트를 생성할 수 없다")
    void rejectCreateByWorkspaceMember() {
        Long workspaceId = 10L;
        String memberEmail = "member@test.com";
        User owner = mock(User.class);
        User member = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);

        when(workspaceRepository.findById(workspaceId)).thenReturn(Optional.of(workspace));
        when(userRepository.findByEmail(memberEmail)).thenReturn(Optional.of(member));
        when(owner.getEmail()).thenReturn("owner@test.com");
        when(workspace.getOwner()).thenReturn(owner);

        CustomException exception = assertThrows(CustomException.class,
                () -> projectService.create(
                        workspaceId,
                        memberEmail,
                        new ProjectCreateRequest("프로젝트", "설명")
                ));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(projectRepository, never()).save(any(Project.class));
    }

    @Test
    @DisplayName("PROJ-003 존재하지 않는 워크스페이스에는 프로젝트를 생성할 수 없다")
    void create_workspaceNotFound() {
        when(workspaceRepository.findById(999L)).thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> projectService.create(
                        999L,
                        "owner@test.com",
                        new ProjectCreateRequest("프로젝트", "설명")
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verifyNoInteractions(userRepository, projectRepository);
    }

    @Test
    @DisplayName("PROJD-003 존재하지 않는 프로젝트는 상세 조회할 수 없다")
    void getProjectDetail_projectNotFound() {
        when(projectRepository.findById(999L)).thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> projectService.getDetail(999L, "member@test.com")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verifyNoInteractions(userRepository, projectMemberRepository);
    }

    @Test
    @DisplayName("PROJU-004 존재하지 않는 프로젝트는 수정할 수 없다")
    void updateProject_projectNotFound() {
        when(projectRepository.findById(999L)).thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> projectService.update(
                        999L,
                        "owner@test.com",
                        new ProjectUpdateRequest("수정", "설명")
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("PROJD-006 프로젝트 MEMBER는 프로젝트를 삭제할 수 없다")
    void deleteProjectByMember() {
        User owner = mock(User.class);
        User member = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);
        Project project = new Project(workspace, "프로젝트", "설명", owner);

        when(projectRepository.findById(100L)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail("member@test.com")).thenReturn(Optional.of(member));
        when(owner.getId()).thenReturn(1L);
        when(member.getId()).thenReturn(2L);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> projectService.delete(100L, "member@test.com")
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verifyNoInteractions(commentRepository, taskRepository, labelRepository, statusRepository,
                projectMemberRepository);
        verify(projectRepository, never()).delete(any(Project.class));
    }

    @Test
    @DisplayName("PROJD-008 존재하지 않는 프로젝트는 삭제할 수 없다")
    void deleteProject_projectNotFound() {
        when(projectRepository.findById(999L)).thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> projectService.delete(999L, "owner@test.com")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verifyNoInteractions(userRepository, commentRepository, taskRepository, labelRepository,
                statusRepository, projectMemberRepository);
    }

}
