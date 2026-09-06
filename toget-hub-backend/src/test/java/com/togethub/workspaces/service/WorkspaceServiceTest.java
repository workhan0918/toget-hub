package com.togethub.workspaces.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.domain.MemberRole;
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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
        verify(workspaceMemberRepository).findByWorkspacesId(workspaceId);
        verify(workspaceMemberRepository).deleteAll(members);
        verify(workspaceRepository).delete(workspace);
    }
}
