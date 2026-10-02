package com.togethub.workspaces.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.domain.MemberRole;
import com.togethub.common.exception.CustomException;
import com.togethub.invite.repository.WorkspaceInviteRepository;
import com.togethub.project.domain.ProjectMember;
import com.togethub.project.repository.ProjectMemberRepository;
import com.togethub.project.repository.ProjectRepository;
import com.togethub.workspaces.domain.WorkspaceMember;
import com.togethub.workspaces.domain.Workspaces;
import com.togethub.workspaces.dto.request.WorkSpaceUpdateRequest;
import com.togethub.workspaces.dto.request.WorkspaceCreateRequest;
import com.togethub.workspaces.dto.response.WorkspaceDetailResponse;
import com.togethub.workspaces.dto.response.WorkspaceResponse;
import com.togethub.workspaces.dto.response.WorkspaceUpdateResponse;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkspaceServiceTest {

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private WorkspaceInviteRepository workspaceInviteRepository;

    @InjectMocks
    private WorkspaceService workspaceService;

    @Test
    @DisplayName("W-01 워크스페이스를 생성하고 생성자를 OWNER 멤버로 등록한다.")
    void create() {
        // given
        String ownerEmail = "owner@test.com";
        User owner = mock(User.class);

        WorkspaceCreateRequest workspaceCreateRequest =
                new WorkspaceCreateRequest("워크스페이스 이름", "워크스페이스 설명");

        when(userRepository.findByEmail(ownerEmail))
                .thenReturn(Optional.of(owner));

        when(owner.getId()).thenReturn(1L);
        when(owner.getName()).thenReturn("소유자");

        when(workspaceRepository.save(any(Workspaces.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // when
        WorkspaceResponse workspaceResponse =
                workspaceService.create(ownerEmail, workspaceCreateRequest);

        // then
        ArgumentCaptor<Workspaces> workspacesCaptor =
                ArgumentCaptor.forClass(Workspaces.class);

        verify(workspaceRepository).save(workspacesCaptor.capture());

        Workspaces createdWorkspace = workspacesCaptor.getValue();

        assertEquals("워크스페이스 이름", createdWorkspace.getName());
        assertEquals("워크스페이스 설명", createdWorkspace.getDescription());
        assertSame(owner, createdWorkspace.getOwner());

        assertEquals("워크스페이스 이름", workspaceResponse.name());
        assertEquals("워크스페이스 설명", workspaceResponse.description());
        assertEquals(1L, workspaceResponse.ownerId());
        assertEquals("소유자", workspaceResponse.ownerName());

        ArgumentCaptor<WorkspaceMember> memberCaptor =
                ArgumentCaptor.forClass(WorkspaceMember.class);

        verify(workspaceMemberRepository).save(memberCaptor.capture());

        WorkspaceMember createdMember = memberCaptor.getValue();

        assertSame(createdWorkspace, createdMember.getWorkspaces());
        assertSame(owner, createdMember.getUser());
        assertEquals(MemberRole.OWNER, createdMember.getRole());

    }

    @Test
    @DisplayName("W-02 사용자가 속한 워크스페이스 목록을 조회한다.")
    void getMyWorkspaces() {
        // given
        User requester = mock(User.class);
        WorkspaceMember member = mock(WorkspaceMember.class);
        Workspaces workspace = mock(Workspaces.class);

        String requesterEmail = "member@test.com";

        // 이메일로 로그인 사용자 조회
        when(userRepository.findByEmail(requesterEmail))
                .thenReturn(Optional.of(requester));


        // 조회된 사용자의 ID
        when(requester.getId()).thenReturn(1L);
        when(requester.getName()).thenReturn("홍길동");

        // 사용자 ID로 가입한 워크스페이스 관계 조회
        when(workspaceMemberRepository.findAllWithWorkspaceByUserId(1L))
                .thenReturn(List.of(member));

        // 가입 관계에서 실제 워크스페이스 조회
        when(member.getWorkspaces()).thenReturn(workspace);


        // 응답 DTO 변환에 필요한 워크스페이스 정보
        when(workspace.getId()).thenReturn(10L);
        when(workspace.getName()).thenReturn("학교 프로젝트");
        when(workspace.getDescription()).thenReturn("팀 협업 공간");
        when(workspace.getOwner()).thenReturn(requester);

        // when
        List<WorkspaceResponse> result =
                workspaceService.getMyWorkspaces(requesterEmail);

        // then
        assertEquals(1, result.size());

        WorkspaceResponse workspaceResponse = result.getFirst();

        assertEquals(10L, workspaceResponse.id());
        assertEquals("학교 프로젝트", workspaceResponse.name());
        assertEquals("팀 협업 공간", workspaceResponse.description());
        assertEquals(1L, workspaceResponse.ownerId());
        assertEquals("홍길동", workspaceResponse.ownerName());

        verify(userRepository).findByEmail(requesterEmail);
        verify(workspaceMemberRepository)
                .findAllWithWorkspaceByUserId(1L);
    }

    @Test
    @DisplayName("W-03 워크스페이스 기본 정보와 멤버 목록을 조회한다.")
    void getDetail() {
        // given
        Long workspaceId = 10L;
        String requesterEmail = "member@test.com";

        User requester = mock(User.class);
        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);
        WorkspaceMember member = mock(WorkspaceMember.class);

        LocalDateTime joinedAt =
                LocalDateTime.of(2026, 9, 1, 10, 0);

        // 워크스페이스 조회
        when(workspaceRepository.findById(workspaceId))
                .thenReturn(Optional.of(workspace));

        // 로그인 사용자 조회
        when(userRepository.findByEmail(requesterEmail))
                .thenReturn(Optional.of(requester));

        when(requester.getId()).thenReturn(2L);
        when(requester.getName()).thenReturn("멤버");
        when(requester.getEmail()).thenReturn(requesterEmail);

        // 요청자가 이 워크스페이스의 멤버라고 설정
        when(workspaceMemberRepository
                .existsByWorkspacesIdAndUserId(workspaceId, 2L))
                .thenReturn(true);

        // 워크스페이스 기본 정보 설정
        when(workspace.getId()).thenReturn(workspaceId);
        when(workspace.getName()).thenReturn("학교 프로젝트");
        when(workspace.getDescription()).thenReturn("팀 협업 공간");
        when(workspace.getOwner()).thenReturn(owner);

        when(owner.getId()).thenReturn(1L);
        when(owner.getName()).thenReturn("소유자");

        // 워크스페이스 멤버 목록 설정
        when(workspaceMemberRepository
                .findAllWithUserByWorkspaceId(workspaceId))
                .thenReturn(List.of(member));

        when(member.getUser()).thenReturn(requester);
        when(member.getRole()).thenReturn(MemberRole.MEMBER);
        when(member.getJoinedAt()).thenReturn(joinedAt);

        // when
        WorkspaceDetailResponse result =
                workspaceService.getDetail(workspaceId, requesterEmail);

        // then: 워크스페이스 기본 정보 확인
        assertEquals(workspaceId, result.workspace().id());
        assertEquals("학교 프로젝트", result.workspace().name());
        assertEquals("팀 협업 공간", result.workspace().description());
        assertEquals(1L, result.workspace().ownerId());
        assertEquals("소유자", result.workspace().ownerName());

        // 멤버 목록 확인
        assertEquals(1, result.members().size());

        var memberResponse = result.members().getFirst();

        assertEquals(2L, memberResponse.userId());
        assertEquals("멤버", memberResponse.name());
        assertEquals(requesterEmail, memberResponse.email());
        assertEquals("MEMBER", memberResponse.role());
        assertEquals(joinedAt, memberResponse.joinedAt());

        // Repository 호출 흐름 확인
        verify(workspaceRepository).findById(workspaceId);
        verify(userRepository).findByEmail(requesterEmail);
        verify(workspaceMemberRepository)
                .existsByWorkspacesIdAndUserId(workspaceId, 2L);
        verify(workspaceMemberRepository)
                .findAllWithUserByWorkspaceId(workspaceId);
    }

    @Test
    @DisplayName("WSD-003 존재하지 않는 워크스페이스는 상세 조회할 수 없다")
    void getDetail_workspaceNotFound() {
        Long workspaceId = 999L;

        when(workspaceRepository.findById(workspaceId))
                .thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> workspaceService.getDetail(workspaceId, "member@test.com")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verifyNoInteractions(userRepository, workspaceMemberRepository);
    }

    @Test
    @DisplayName("WSD-004 워크스페이스 비멤버는 상세 조회할 수 없다")
    void getDetail_nonMember() {
        Long workspaceId = 10L;
        String requesterEmail = "outsider@test.com";
        Workspaces workspace = mock(Workspaces.class);
        User requester = mock(User.class);

        when(workspaceRepository.findById(workspaceId))
                .thenReturn(Optional.of(workspace));
        when(userRepository.findByEmail(requesterEmail))
                .thenReturn(Optional.of(requester));
        when(requester.getId()).thenReturn(3L);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(workspaceId, 3L))
                .thenReturn(false);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> workspaceService.getDetail(workspaceId, requesterEmail)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(workspaceMemberRepository, never())
                .findAllWithUserByWorkspaceId(workspaceId);
    }

    @Test
    @DisplayName("W-04 워크스페이스 OWNER는 이름과 설명을 수정할 수 있다")
    void updateByOwner() {
        // given
        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);

        WorkSpaceUpdateRequest updateRequest =
                new WorkSpaceUpdateRequest("수정 후 이름", "수정 후 설명");

        when(workspaceRepository.findById(10L))
                .thenReturn(Optional.of(workspace));

        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn("owner@test.com");

        when(workspace.getId()).thenReturn(10L);
        when(workspace.getName()).thenReturn("수정 후 이름");
        when(workspace.getDescription()).thenReturn("수정 후 설명");

        // when
        WorkspaceUpdateResponse workspaceUpdateResponse =
                workspaceService.update(10L, "owner@test.com", updateRequest);

        // then
        verify(workspace).update("수정 후 이름", "수정 후 설명");

        assertEquals(10L, workspaceUpdateResponse.id());
        assertEquals("수정 후 이름", workspaceUpdateResponse.name());
        assertEquals("수정 후 설명", workspaceUpdateResponse.description());
    }

    @Test
    @DisplayName("WSU-002 워크스페이스 MEMBER는 수정할 수 없다")
    void updateByMember() {
        Workspaces workspace = mock(Workspaces.class);
        User owner = mock(User.class);

        when(workspaceRepository.findById(10L))
                .thenReturn(Optional.of(workspace));
        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn("owner@test.com");

        CustomException exception = assertThrows(
                CustomException.class,
                () -> workspaceService.update(
                        10L,
                        "member@test.com",
                        new WorkSpaceUpdateRequest("수정", "설명")
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(workspace, never()).update(anyString(), anyString());
    }

    @Test
    @DisplayName("WSU-005 존재하지 않는 워크스페이스는 수정할 수 없다")
    void update_workspaceNotFound() {
        when(workspaceRepository.findById(999L))
                .thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> workspaceService.update(
                        999L,
                        "owner@test.com",
                        new WorkSpaceUpdateRequest("수정", "설명")
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("W-05 OWNER는 하위 프로젝트가 없는 워크스페이스를 삭제할 수 있다")
    void delete() {
        // given
        Long workspaceId = 10L;
        String ownerEmail = "owner@test.com";

        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);
        WorkspaceMember member = mock(WorkspaceMember.class);

        List<WorkspaceMember> members = List.of(member);

        // 삭제할 워크스페이스 조회
        when(workspaceRepository.findById(workspaceId))
                .thenReturn(Optional.of(workspace));

        // 요청자가 OWNER라고 설정
        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn(ownerEmail);

        // 하위 프로젝트가 없다고 설정
        when(projectRepository.countByWorkspaceId(workspaceId))
                .thenReturn(0L);

        // 삭제할 워크스페이스 멤버 목록
        when(workspaceMemberRepository.findByWorkspacesId(workspaceId))
                .thenReturn(members);

        // when
        workspaceService.delete(workspaceId, ownerEmail);

        // then
        verify(workspaceRepository).findById(workspaceId);
        verify(projectRepository).countByWorkspaceId(workspaceId);
        InOrder deletionOrder = inOrder(workspaceInviteRepository, workspaceMemberRepository, workspaceRepository);
        deletionOrder.verify(workspaceInviteRepository).deleteByWorkspaceId(workspaceId);
        deletionOrder.verify(workspaceMemberRepository).findByWorkspacesId(workspaceId);
        deletionOrder.verify(workspaceMemberRepository).deleteAll(members);
        deletionOrder.verify(workspaceRepository).delete(workspace);
    }

    @Test
    @DisplayName("WSD-006 하위 프로젝트가 있으면 워크스페이스를 삭제할 수 없다")
    void delete_withProjects() {
        Long workspaceId = 10L;
        Workspaces workspace = mock(Workspaces.class);
        User owner = mock(User.class);

        when(workspaceRepository.findById(workspaceId))
                .thenReturn(Optional.of(workspace));
        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn("owner@test.com");
        when(projectRepository.countByWorkspaceId(workspaceId))
                .thenReturn(1L);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> workspaceService.delete(workspaceId, "owner@test.com")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verify(workspaceInviteRepository, never()).deleteByWorkspaceId(workspaceId);
        verify(workspaceMemberRepository, never()).deleteAll(anyList());
        verify(workspaceRepository, never()).delete(any(Workspaces.class));
    }

    @Test
    @DisplayName("WSD-007 MEMBER는 워크스페이스를 삭제할 수 없다")
    void deleteByMember() {
        Long workspaceId = 10L;
        Workspaces workspace = mock(Workspaces.class);
        User owner = mock(User.class);

        when(workspaceRepository.findById(workspaceId))
                .thenReturn(Optional.of(workspace));
        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn("owner@test.com");

        CustomException exception = assertThrows(
                CustomException.class,
                () -> workspaceService.delete(workspaceId, "member@test.com")
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(projectRepository, never()).countByWorkspaceId(workspaceId);
    }

    @Test
    @DisplayName("WSD-008 존재하지 않는 워크스페이스는 삭제할 수 없다")
    void delete_workspaceNotFound() {
        when(workspaceRepository.findById(999L))
                .thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> workspaceService.delete(999L, "owner@test.com")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("WM-02 OWNER가 MEMBER를 정상 추방")
    void removeMember_success() {
        // given
        Long workspaceId = 10L;
        Long targetUserId = 2L;
        String ownerEmail = "owner@test.com";

        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);
        WorkspaceMember targetMember = mock(WorkspaceMember.class);
        ProjectMember projectMember = mock(ProjectMember.class);

        List<ProjectMember> projectMembers = List.of(projectMember);

        // 1. 워크스페이스가 존재한다.
        when(workspaceRepository.findById(workspaceId))
                .thenReturn(Optional.of(workspace));

        // 2. 요청자는 OWNER
        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn(ownerEmail);
        when(owner.getId()).thenReturn(1L);

        // 3. 추방 대상이 워크스페이스 멤버로 존재한다.
        when(workspaceMemberRepository
                .findByWorkspacesIdAndUserId(workspaceId, targetUserId))
                .thenReturn(Optional.of(targetMember));

        // 4. 대상 사용자가 가입한 하위 프로젝트 멤버 정보가 존재한다.
        when(projectMemberRepository
                .findAllByProjectWorkspaceIdAndUserId(
                        workspaceId,
                        targetUserId
                ))
                .thenReturn(projectMembers);
        // when
        workspaceService.removeMember(
                workspaceId,
                targetUserId,
                ownerEmail
        );

        // then
        verify(projectMemberRepository)
                .deleteAll(projectMembers);
        verify(workspaceMemberRepository)
                .delete(targetMember);

    }

    @Test
    @DisplayName("WM-02 MEMBER가 추방 요청 403 반환")
    void removeMember_failed() {
        // given
        Long workspaceId = 10L;
        Long targetUserId = 2L;

        String ownerEmail = "owner@test.com";
        String requesterEmail = "member@test.com";

        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);

        // 1. 워크스페이스가 존재한다.
        when(workspaceRepository.findById(workspaceId))
                .thenReturn(Optional.of(workspace));
        // 2. 요청자는 MEMBER
        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn(ownerEmail);

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> workspaceService.removeMember(
                        workspaceId,
                        targetUserId,
                        requesterEmail
                )
        );

        // then
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());

        verifyNoInteractions(projectMemberRepository);

        verify(workspaceMemberRepository, never())
                .delete(any(WorkspaceMember.class));
    }

    @Test
    @DisplayName("WM-02 존재하지 않는 워크스페이스 멤버를 추방 404")
    void removeMember_notFound() {
        // given
        Long workspaceId = 10L;
        Long targetUserId = 999L;
        String ownerEmail = "owner@test.com";

        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);

        when(workspaceRepository.findById(workspaceId))
                .thenReturn(Optional.of(workspace));

        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn(ownerEmail);

        when(workspaceMemberRepository
                .findByWorkspacesIdAndUserId(workspaceId, targetUserId))
                .thenReturn(Optional.empty());

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> workspaceService.removeMember(
                        workspaceId,
                        targetUserId,
                        ownerEmail
                )
        );
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verifyNoInteractions(projectMemberRepository);
        verify(workspaceMemberRepository, never())
                .delete(any(WorkspaceMember.class));
    }

    @Test
    @DisplayName("WM-02 OWNER가 자기 자신을 추방하면 409를 반환한다")
    void removeMember_ownerSelfRemoved() {
        Long workspaceId = 10L;
        Long ownerId = 1L;
        String ownerEmail = "owner@test.com";

        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);
        WorkspaceMember ownerMember = mock(WorkspaceMember.class);

        when(workspaceRepository.findById(workspaceId))
                .thenReturn(Optional.of(workspace));

        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn(ownerEmail);
        when(owner.getId()).thenReturn(ownerId);

        when(workspaceMemberRepository
                .findByWorkspacesIdAndUserId(workspaceId, ownerId))
                .thenReturn(Optional.of(ownerMember));

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> workspaceService.removeMember(
                        workspaceId,
                        ownerId,
                        ownerEmail
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verifyNoInteractions(projectMemberRepository);
        verify(workspaceMemberRepository, never())
                .delete(any(WorkspaceMember.class));
    }
}
