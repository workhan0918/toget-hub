package com.togethub.project.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.domain.MemberRole;
import com.togethub.common.exception.CustomException;
import com.togethub.project.domain.Project;
import com.togethub.project.domain.ProjectMember;
import com.togethub.project.dto.request.ProjectMemberAddRequest;
import com.togethub.project.dto.response.ProjectMemberResponse;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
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
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class ProjectMemberServiceTest {

    @Mock private ProjectMemberRepository projectMemberRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private UserRepository userRepository;
    @Mock private WorkspaceMemberRepository workspaceMemberRepository;

    @InjectMocks private ProjectMemberService projectMemberService;

    @Test
    @DisplayName("PM-001 프로젝트 OWNER는 워크스페이스 멤버를 프로젝트에 추가할 수 있다")
    void addMember() {
        Project project = project();
        User owner = user("owner@test.com", 1L);
        User target = user("member@test.com", 2L);

        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(20L, 2L)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(10L, 2L)).thenReturn(false);
        when(projectMemberRepository.save(any(ProjectMember.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProjectMemberResponse response = projectMemberService.addMember(
                10L, owner.getEmail(), new ProjectMemberAddRequest(2L));

        assertEquals(2L, response.userId());
        assertEquals("MEMBER", response.role());
        verify(projectMemberRepository).save(any(ProjectMember.class));
    }

    @Test
    @DisplayName("PM-003 프로젝트 OWNER가 아니면 멤버를 추가할 수 없다")
    void addMemberByNonOwner() {
        Project project = project();
        User owner = user("owner@test.com", 1L);
        User member = user("member@test.com", 2L);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(member.getEmail())).thenReturn(Optional.of(member));

        CustomException exception = assertThrows(CustomException.class,
                () -> projectMemberService.addMember(10L, member.getEmail(), new ProjectMemberAddRequest(3L)));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(projectMemberRepository, never()).save(any());
    }

    @Test
    @DisplayName("PM-004 존재하지 않는 사용자는 프로젝트 멤버로 추가할 수 없다")
    void addMemberWithUnknownUser() {
        Project project = project();
        User owner = user("owner@test.com", 1L);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        CustomException exception = assertThrows(CustomException.class,
                () -> projectMemberService.addMember(10L, owner.getEmail(), new ProjectMemberAddRequest(999L)));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("PM-005 워크스페이스 비멤버는 프로젝트 멤버로 추가할 수 없다")
    void addNonWorkspaceMember() {
        Project project = project();
        User owner = user("owner@test.com", 1L);
        User target = user("external@test.com", 3L);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        when(userRepository.findById(3L)).thenReturn(Optional.of(target));
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(20L, 3L)).thenReturn(false);

        CustomException exception = assertThrows(CustomException.class,
                () -> projectMemberService.addMember(10L, owner.getEmail(), new ProjectMemberAddRequest(3L)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }

    @Test
    @DisplayName("PM-006 이미 프로젝트 멤버인 사용자는 중복 추가할 수 없다")
    void addDuplicateMember() {
        Project project = project();
        User owner = user("owner@test.com", 1L);
        User target = user("member@test.com", 2L);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(20L, 2L)).thenReturn(true);
        when(projectMemberRepository.existsByProjectIdAndUserId(10L, 2L)).thenReturn(true);

        CustomException exception = assertThrows(CustomException.class,
                () -> projectMemberService.addMember(10L, owner.getEmail(), new ProjectMemberAddRequest(2L)));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
    }

    @Test
    @DisplayName("PM-007 워크스페이스 멤버는 프로젝트 멤버 목록을 조회할 수 있다")
    void listMembers() {
        Project project = project();
        User requester = user("member@test.com", 2L);
        User target = user("target@test.com", 3L);
        ProjectMember member = new ProjectMember(project, target, MemberRole.MEMBER);

        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(requester.getEmail())).thenReturn(Optional.of(requester));
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(20L, 2L)).thenReturn(true);
        when(projectMemberRepository.findByProjectIdWithUser(10L)).thenReturn(List.of(member));

        List<ProjectMemberResponse> response = projectMemberService.getMembers(10L, requester.getEmail());

        assertEquals(1, response.size());
        assertEquals(3L, response.get(0).userId());
        verify(projectMemberRepository).findByProjectIdWithUser(10L);
        verify(projectMemberRepository, never()).findByProjectId(10L);
    }

    @Test
    @DisplayName("PM-008 워크스페이스 비멤버는 프로젝트 멤버 목록을 조회할 수 없다")
    void rejectListForNonWorkspaceMember() {
        Project project = project();
        User requester = user("outsider@test.com", 9L);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findByEmail(requester.getEmail())).thenReturn(Optional.of(requester));
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(20L, 9L)).thenReturn(false);

        CustomException exception = assertThrows(CustomException.class,
                () -> projectMemberService.getMembers(10L, requester.getEmail()));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(projectMemberRepository, never()).findByProjectIdWithUser(any());
    }

    @Test
    @DisplayName("PM-009 프로젝트 OWNER는 프로젝트 멤버를 제거할 수 있다")
    void removeMember() {
        Project project = project();
        User owner = user("owner@test.com", 1L);
        User target = user("member@test.com", 2L);
        ProjectMember projectMember = new ProjectMember(project, target, MemberRole.MEMBER);

        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(userRepository.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        when(projectMemberRepository.findByProjectIdAndUserId(10L, 2L))
                .thenReturn(Optional.of(projectMember));

        projectMemberService.removeMember(10L, owner.getEmail(), 2L);

        verify(projectMemberRepository).delete(projectMember);
    }

    @Test
    @DisplayName("PM-010 프로젝트 OWNER는 자기 자신을 제거할 수 없다")
    void removeMember_ownerSelf() {
        Project project = project();
        User owner = user("owner@test.com", 1L);

        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(userRepository.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));

        CustomException exception = assertThrows(
                CustomException.class,
                () -> projectMemberService.removeMember(10L, owner.getEmail(), 1L)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verify(projectMemberRepository, never()).delete(any(ProjectMember.class));
    }

    @Test
    @DisplayName("PM-011 프로젝트 OWNER가 아니면 멤버를 제거할 수 없다")
    void removeMemberByNonOwner() {
        Project project = project();
        User owner = user("owner@test.com", 1L);
        User requester = user("member@test.com", 2L);
        User target = user("target@test.com", 3L);

        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(3L)).thenReturn(Optional.of(target));
        when(userRepository.findByEmail(requester.getEmail())).thenReturn(Optional.of(requester));

        CustomException exception = assertThrows(
                CustomException.class,
                () -> projectMemberService.removeMember(10L, requester.getEmail(), 3L)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(projectMemberRepository, never()).delete(any(ProjectMember.class));
    }

    @Test
    @DisplayName("PM-012 프로젝트에 속하지 않은 멤버는 제거할 수 없다")
    void removeMember_notFound() {
        Project project = project();
        User owner = user("owner@test.com", 1L);
        User target = user("target@test.com", 3L);

        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(3L)).thenReturn(Optional.of(target));
        when(userRepository.findByEmail(owner.getEmail())).thenReturn(Optional.of(owner));
        when(projectMemberRepository.findByProjectIdAndUserId(10L, 3L))
                .thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> projectMemberService.removeMember(10L, owner.getEmail(), 3L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verify(projectMemberRepository, never()).delete(any(ProjectMember.class));
    }

    private Project project() {
        Workspaces workspace = mock(Workspaces.class);
        User owner = user("owner@test.com", 1L);
        lenient().when(workspace.getId()).thenReturn(20L);
        lenient().when(workspace.getOwner()).thenReturn(owner);
        return new Project(workspace, "프로젝트", "설명", owner);
    }

    private User user(String email, Long id) {
        User user = mock(User.class);
        lenient().when(user.getEmail()).thenReturn(email);
        lenient().when(user.getId()).thenReturn(id);
        lenient().when(user.getName()).thenReturn(email.substring(0, email.indexOf('@')));
        return user;
    }
}
