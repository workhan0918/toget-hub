package com.togethub.workspaces.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.domain.MemberRole;
import com.togethub.common.exception.CustomException;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.workspaces.domain.WorkspaceMember;
import com.togethub.workspaces.domain.Workspaces;
import com.togethub.workspaces.dto.response.WorkspaceDetailResponse;
import com.togethub.workspaces.dto.response.WorkspaceResponse;
import com.togethub.workspaces.repository.WorkspaceMemberRepository;
import com.togethub.workspaces.repository.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkspaceServiceTest {

    private WorkspaceRepository workspaceRepository;
    private WorkspaceMemberRepository workspaceMemberRepository;
    private UserRepository userRepository;
    private WorkspaceService workspaceService;

    @BeforeEach
    void setUp() {
        workspaceRepository = mock(WorkspaceRepository.class);
        workspaceMemberRepository = mock(WorkspaceMemberRepository.class);
        ProjectRepository projectRepository = mock(ProjectRepository.class);
        userRepository = mock(UserRepository.class);
        workspaceService = new WorkspaceService(
                workspaceRepository,
                workspaceMemberRepository,
                projectRepository,
                userRepository
        );
    }

    @Test
    @DisplayName("로그인 사용자가 멤버인 워크스페이스만 조회한다")
    void getMyWorkspaces() {
        User requester = mock(User.class);
        Workspaces workspaces = mockWorkspace(requester);
        WorkspaceMember membership = mock(WorkspaceMember.class);

        when(requester.getId()).thenReturn(1L);
        when(userRepository.findByEmail("member@test.com")).thenReturn(Optional.of(requester));
        when(workspaceMemberRepository.findAllWithWorkspaceByUserId(1L))
                .thenReturn(List.of(membership));
        when(membership.getWorkspaces()).thenReturn(workspaces);

        List<WorkspaceResponse> result = workspaceService.getMyWorkspaces("member@test.com");

        assertEquals(1, result.size());
        assertEquals(10L, result.getFirst().id());
        assertEquals("학교 프로젝트", result.getFirst().name());
    }

    @Test
    @DisplayName("워크스페이스 멤버는 기본 정보와 멤버 목록을 조회한다")
    void getDetail() {
        User requester = mock(User.class);
        User memberUser = mock(User.class);
        Workspaces workspaces = mockWorkspace(requester);
        WorkspaceMember member = mock(WorkspaceMember.class);
        LocalDateTime joinedAt = LocalDateTime.of(2026, 9, 1, 10, 0);

        when(requester.getId()).thenReturn(1L);
        when(userRepository.findByEmail("member@test.com")).thenReturn(Optional.of(requester));
        when(workspaceRepository.findById(10L)).thenReturn(Optional.of(workspaces));
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 1L)).thenReturn(true);
        when(workspaceMemberRepository.findAllWithUserByWorkspaceId(10L)).thenReturn(List.of(member));
        when(member.getUser()).thenReturn(memberUser);
        when(member.getRole()).thenReturn(MemberRole.MEMBER);
        when(member.getJoinedAt()).thenReturn(joinedAt);
        when(memberUser.getId()).thenReturn(2L);
        when(memberUser.getName()).thenReturn("홍길동");
        when(memberUser.getEmail()).thenReturn("hong@test.com");

        WorkspaceDetailResponse result = workspaceService.getDetail(10L, "member@test.com");

        assertEquals(10L, result.workspace().id());
        assertEquals(1, result.members().size());
        assertEquals(2L, result.members().getFirst().userId());
        assertEquals("hong@test.com", result.members().getFirst().email());
        assertEquals("MEMBER", result.members().getFirst().role());
    }

    @Test
    @DisplayName("워크스페이스 비멤버는 상세 정보를 조회할 수 없다")
    void getDetailForbiddenForNonMember() {
        User requester = mock(User.class);
        Workspaces workspaces = mockWorkspace(requester);

        when(requester.getId()).thenReturn(1L);
        when(userRepository.findByEmail("outsider@test.com")).thenReturn(Optional.of(requester));
        when(workspaceRepository.findById(10L)).thenReturn(Optional.of(workspaces));
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(10L, 1L)).thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> workspaceService.getDetail(10L, "outsider@test.com")
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(workspaceMemberRepository, never()).findAllWithUserByWorkspaceId(10L);
    }

    private Workspaces mockWorkspace(User owner) {
        Workspaces workspaces = mock(Workspaces.class);
        when(workspaces.getId()).thenReturn(10L);
        when(workspaces.getName()).thenReturn("학교 프로젝트");
        when(workspaces.getDescription()).thenReturn("팀 협업 공간");
        when(workspaces.getOwner()).thenReturn(owner);
        when(workspaces.getCreatedAt()).thenReturn(LocalDateTime.of(2026, 9, 1, 9, 0));
        when(workspaces.getUpdatedAt()).thenReturn(LocalDateTime.of(2026, 9, 1, 9, 0));
        when(owner.getId()).thenReturn(1L);
        when(owner.getName()).thenReturn("소유자");
        return workspaces;
    }
}
