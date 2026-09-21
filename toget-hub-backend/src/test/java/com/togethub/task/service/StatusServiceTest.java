package com.togethub.task.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.exception.CustomException;
import com.togethub.project.domain.Project;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.task.domain.Status;
import com.togethub.task.dto.response.StatusResponse;
import com.togethub.task.repository.StatusRepository;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatusServiceTest {

    @Mock
    private StatusRepository statusRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private StatusService statusService;

    @Test
    @DisplayName("STATUS-001 프로젝트 멤버는 position 순서의 상태 목록을 조회할 수 있다")
    void getStatusesByProjectMember() {
        Long projectId = 100L;
        String email = "member@test.com";
        User member = mock(User.class);
        Project project = mock(Project.class);
        Workspaces workspace = mock(Workspaces.class);
        Status todo = new Status(project, "할 일", "#6B7280", true, 0);
        Status done = new Status(project, "완료", "#22C55E", true, 1);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(member));
        when(member.getId()).thenReturn(1L);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 1L)).thenReturn(true);
        when(project.getWorkspace()).thenReturn(workspace);
        when(workspace.getId()).thenReturn(10L);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 1L)).thenReturn(true);
        when(statusRepository.findByProjectIdOrderByPosition(projectId))
                .thenReturn(List.of(todo, done));

        List<StatusResponse> result = statusService.getStatuses(projectId, email);

        assertEquals(2, result.size());
        assertEquals("할 일", result.get(0).name());
        assertEquals(0, result.get(0).position());
        assertEquals("완료", result.get(1).name());
        assertEquals(1, result.get(1).position());
        verify(statusRepository).findByProjectIdOrderByPosition(projectId);
    }

    @Test
    @DisplayName("STATUS-003 프로젝트 멤버가 아니어도 워크스페이스 멤버면 상태 목록을 조회할 수 있다")
    void getStatusesByWorkspaceMember() {
        Long projectId = 100L;
        String email = "workspace-member@test.com";
        User member = mock(User.class);
        Project project = mock(Project.class);
        Workspaces workspace = mock(Workspaces.class);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(member));
        when(member.getId()).thenReturn(2L);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 2L)).thenReturn(false);
        when(project.getWorkspace()).thenReturn(workspace);
        when(workspace.getId()).thenReturn(10L);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 2L)).thenReturn(true);
        when(statusRepository.findByProjectIdOrderByPosition(projectId)).thenReturn(List.of());

        List<StatusResponse> result = statusService.getStatuses(projectId, email);

        assertEquals(0, result.size());
        verify(statusRepository).findByProjectIdOrderByPosition(projectId);
    }

    @Test
    @DisplayName("STATUS-004 프로젝트와 워크스페이스의 외부 사용자는 상태 목록을 조회할 수 없다")
    void rejectGetStatusesByOutsider() {
        Long projectId = 100L;
        String email = "outsider@test.com";
        User outsider = mock(User.class);
        Project project = mock(Project.class);
        Workspaces workspace = mock(Workspaces.class);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(outsider));
        when(outsider.getId()).thenReturn(3L);
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, 3L)).thenReturn(false);
        when(project.getWorkspace()).thenReturn(workspace);
        when(workspace.getId()).thenReturn(10L);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 3L)).thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> statusService.getStatuses(projectId, email)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        assertEquals("프로젝트를 열람할 권한이 없습니다.", exception.getMessage());
        verify(statusRepository, never()).findByProjectIdOrderByPosition(projectId);
    }

    @Test
    @DisplayName("STATUS-005 존재하지 않는 프로젝트의 상태 목록을 조회할 수 없다")
    void rejectGetStatusesWhenProjectNotFound() {
        Long projectId = 999L;

        when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> statusService.getStatuses(projectId, "member@test.com")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertEquals("프로젝트를 찾을 수 없습니다.", exception.getMessage());
        verify(userRepository, never()).findByEmail("member@test.com");
        verify(statusRepository, never()).findByProjectIdOrderByPosition(projectId);
    }

    @Test
    @DisplayName("인증 사용자 정보를 찾을 수 없으면 상태 목록을 조회할 수 없다")
    void rejectGetStatusesWhenUserNotFound() {
        Long projectId = 100L;
        String email = "missing@test.com";

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(mock(Project.class)));
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> statusService.getStatuses(projectId, email)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertEquals("유저를 찾을 수 없습니다.", exception.getMessage());
        verify(statusRepository, never()).findByProjectIdOrderByPosition(projectId);
    }
}
