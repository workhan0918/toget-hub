package com.togethub.invite.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.domain.MemberRole;
import com.togethub.common.exception.CustomException;
import com.togethub.invite.domain.InviteStatus;
import com.togethub.invite.domain.WorkspaceInvite;
import com.togethub.invite.dto.request.InviteCreateRequest;
import com.togethub.invite.dto.response.InviteAcceptResponse;
import com.togethub.invite.dto.response.InviteCreateResponse;
import com.togethub.invite.repository.WorkspaceInviteRepository;
import com.togethub.workspaces.domain.WorkspaceMember;
import com.togethub.workspaces.domain.Workspaces;
import com.togethub.workspaces.repository.WorkspaceMemberRepository;
import com.togethub.workspaces.repository.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InviteServiceTest {

    private static final Long WORKSPACE_ID = 1L;
    private static final String OWNER_EMAIL = "owner@test.com";

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;

    @Mock
    private WorkspaceInviteRepository workspaceInviteRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private GmailInviteMailService gmailInviteMailService;

    private InviteService inviteService;

    @BeforeEach
    void setUp() {
        inviteService = new InviteService(
                workspaceRepository,
                workspaceMemberRepository,
                workspaceInviteRepository,
                userRepository,
                gmailInviteMailService,
                "http://localhost:5173/"
        );
    }

    @Test
    @DisplayName("INV-01 OWNER가 멤버 초대를 생성하면 저장하고 메일을 발송한다")
    void createInvitation() {
        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);
        InviteCreateRequest request = new InviteCreateRequest("Member@Test.com ");

        when(workspaceRepository.findById(WORKSPACE_ID)).thenReturn(Optional.of(workspace));
        when(userRepository.findByEmail(OWNER_EMAIL)).thenReturn(Optional.of(owner));
        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn(OWNER_EMAIL);
        when(workspace.getName()).thenReturn("취업 준비");
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserEmailIgnoreCase(
                WORKSPACE_ID,
                "member@test.com"
        )).thenReturn(false);
        when(workspaceInviteRepository.findFirstByWorkspacesIdAndEmailIgnoreCaseAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(WORKSPACE_ID),
                org.mockito.ArgumentMatchers.eq("member@test.com"),
                org.mockito.ArgumentMatchers.eq(InviteStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(Optional.empty());
        when(workspaceInviteRepository.save(any(WorkspaceInvite.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InviteCreateResponse response = inviteService.createInvitation(WORKSPACE_ID, OWNER_EMAIL, request);

        ArgumentCaptor<WorkspaceInvite> invitationCaptor = ArgumentCaptor.forClass(WorkspaceInvite.class);
        verify(workspaceInviteRepository).save(invitationCaptor.capture());

        WorkspaceInvite invitation = invitationCaptor.getValue();
        assertEquals("member@test.com", invitation.getEmail());
        assertEquals(InviteStatus.PENDING, invitation.getStatus());
        assertEquals(response.token(), invitation.getToken());
        assertEquals(response.expiresAt(), invitation.getExpiresAt());
        assertEquals(1, invitation.getSendCount());
        assertEquals("http://localhost:5173/invitations/" + response.token(), response.inviteUrl());
        assertFalse(response.inviteUrl().contains("//invitations"));

        verify(gmailInviteMailService).sendInvitation(
                "member@test.com",
                "취업 준비",
                response.inviteUrl(),
                response.token(),
                response.expiresAt()
        );
    }

    @Test
    @DisplayName("INV-01 OWNER가 아니면 초대할 수 없다")
    void createInvitation_nonOwner() {
        User requester = mock(User.class);
        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);

        when(workspaceRepository.findById(WORKSPACE_ID)).thenReturn(Optional.of(workspace));
        when(userRepository.findByEmail("member@test.com")).thenReturn(Optional.of(requester));
        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn(OWNER_EMAIL);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> inviteService.createInvitation(
                        WORKSPACE_ID,
                        "member@test.com",
                        new InviteCreateRequest("new@test.com")
                )
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(workspaceInviteRepository, never()).save(any());
        verify(gmailInviteMailService, never()).sendInvitation(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("INV-01 이미 워크스페이스 멤버인 이메일은 초대할 수 없다")
    void createInvitation_existingMember() {
        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);

        when(workspaceRepository.findById(WORKSPACE_ID)).thenReturn(Optional.of(workspace));
        when(userRepository.findByEmail(OWNER_EMAIL)).thenReturn(Optional.of(owner));
        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn(OWNER_EMAIL);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserEmailIgnoreCase(
                WORKSPACE_ID,
                "member@test.com"
        )).thenReturn(true);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> inviteService.createInvitation(
                        WORKSPACE_ID,
                        OWNER_EMAIL,
                        new InviteCreateRequest("member@test.com")
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verify(workspaceInviteRepository, never()).save(any());
        verify(gmailInviteMailService, never()).sendInvitation(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("INV-01 유효한 초대가 3회 발송됐으면 추가 발송을 거부한다")
    void createInvitation_pendingInvitation() {
        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);

        when(workspaceRepository.findById(WORKSPACE_ID)).thenReturn(Optional.of(workspace));
        when(userRepository.findByEmail(OWNER_EMAIL)).thenReturn(Optional.of(owner));
        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn(OWNER_EMAIL);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserEmailIgnoreCase(
                WORKSPACE_ID,
                "member@test.com"
        )).thenReturn(false);
        WorkspaceInvite existing = new WorkspaceInvite(workspace, "member@test.com", "existing-token", owner, LocalDateTime.now().plusHours(1));
        existing.markSent();
        existing.markSent();
        existing.markSent();
        when(workspaceInviteRepository.findFirstByWorkspacesIdAndEmailIgnoreCaseAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(WORKSPACE_ID),
                org.mockito.ArgumentMatchers.eq("member@test.com"),
                org.mockito.ArgumentMatchers.eq(InviteStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(Optional.of(existing));

        CustomException exception = assertThrows(
                CustomException.class,
                () -> inviteService.createInvitation(
                        WORKSPACE_ID,
                        OWNER_EMAIL,
                        new InviteCreateRequest("member@test.com")
                )
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, exception.getStatus());
        verify(workspaceInviteRepository, never()).save(any());
        verify(gmailInviteMailService, never()).sendInvitation(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("INV-01 같은 워크스페이스의 유효한 초대는 기존 코드로 3회까지 재전송한다")
    void resendPendingInvitation() {
        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);
        WorkspaceInvite existing = new WorkspaceInvite(workspace, "member@test.com", "existing-token", owner, LocalDateTime.now().plusHours(1));
        existing.markSent();

        when(workspaceRepository.findById(WORKSPACE_ID)).thenReturn(Optional.of(workspace));
        when(userRepository.findByEmail(OWNER_EMAIL)).thenReturn(Optional.of(owner));
        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn(OWNER_EMAIL);
        when(workspace.getName()).thenReturn("취업 준비");
        when(workspaceInviteRepository.findFirstByWorkspacesIdAndEmailIgnoreCaseAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(WORKSPACE_ID),
                org.mockito.ArgumentMatchers.eq("member@test.com"),
                org.mockito.ArgumentMatchers.eq(InviteStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(Optional.of(existing));

        InviteCreateResponse response = inviteService.createInvitation(
                WORKSPACE_ID, OWNER_EMAIL, new InviteCreateRequest("member@test.com"));

        assertEquals("existing-token", response.token());
        assertEquals(2, existing.getSendCount());
        verify(workspaceInviteRepository, never()).save(any());
        verify(gmailInviteMailService).sendInvitation(
                "member@test.com", "취업 준비", response.inviteUrl(), "existing-token", existing.getExpiresAt());
    }

    @Test
    @DisplayName("INV-01 메일 발송 실패 시 재전송 횟수를 늘리지 않는다")
    void failedResendDoesNotIncrementCount() {
        User owner = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);
        WorkspaceInvite existing = new WorkspaceInvite(workspace, "member@test.com", "existing-token", owner, LocalDateTime.now().plusHours(1));
        existing.markSent();

        when(workspaceRepository.findById(WORKSPACE_ID)).thenReturn(Optional.of(workspace));
        when(userRepository.findByEmail(OWNER_EMAIL)).thenReturn(Optional.of(owner));
        when(workspace.getOwner()).thenReturn(owner);
        when(owner.getEmail()).thenReturn(OWNER_EMAIL);
        when(workspace.getName()).thenReturn("취업 준비");
        when(workspaceInviteRepository.findFirstByWorkspacesIdAndEmailIgnoreCaseAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                org.mockito.ArgumentMatchers.eq(WORKSPACE_ID),
                org.mockito.ArgumentMatchers.eq("member@test.com"),
                org.mockito.ArgumentMatchers.eq(InviteStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(Optional.of(existing));
        org.mockito.Mockito.doThrow(new CustomException(HttpStatus.BAD_GATEWAY, "발송 실패"))
                .when(gmailInviteMailService).sendInvitation(any(), any(), any(), any(), any());

        assertThrows(CustomException.class, () -> inviteService.createInvitation(
                WORKSPACE_ID, OWNER_EMAIL, new InviteCreateRequest("member@test.com")));

        assertEquals(1, existing.getSendCount());
    }

    @Test
    @DisplayName("INV-02 초대받은 사용자가 수락하면 워크스페이스 멤버로 등록된다")
    void acceptInvitation() {
        // given
        String token = "invite-token"; // 임의의 token과 memberEmail 생성
        String memberEmail = "member@test.com";

        User inviter = mock(User.class); // 테스트에 필요한 User와 Workspace 가짜 객체 생성
        User member = mock(User.class);
        Workspaces workspace = mock(Workspaces.class);

        WorkspaceInvite invite = new WorkspaceInvite(
                workspace,
                memberEmail,
                token,
                inviter,
                LocalDateTime.now().plusHours(1)
        );
        // 여기서 when 해주는 부분은 service나 repository에서 사용하는 메소드들이 DB에서 정보를 꺼내오기때문에
        // DB를 조회하지말고 thenReturn 뒤에 오는 객체를 반환하라라는 뜻
        when(workspaceInviteRepository.findByToken(token))
                .thenReturn(Optional.of(invite));

        when(userRepository.findByEmail(memberEmail))
                .thenReturn(Optional.of(member));

        when(member.getId()).thenReturn(2L);
        when(member.getEmail()).thenReturn(memberEmail);
        when(workspace.getId()).thenReturn(WORKSPACE_ID);
        when(workspace.getName()).thenReturn("취업 준비");

        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(
                WORKSPACE_ID,
                2L
        )).thenReturn(false);

        // when

        // 실제로 service를 불러와서 테스트함
        InviteAcceptResponse response =
                inviteService.acceptInvitation(token, memberEmail);

        // ArgumentCaptor로 Repository의 save()에 전달된 객체를 가로챔
        ArgumentCaptor<WorkspaceMember> memberCaptor =
                ArgumentCaptor.forClass(WorkspaceMember.class);

        // verify() : Mock 객체와 메소드가 실제로 호출되었는지 검증
        verify(workspaceMemberRepository).save(memberCaptor.capture());

        WorkspaceMember savedMember = memberCaptor.getValue();

        // then
        // service 실행한 결과값이 기대값과 맞는지 검증

        // 저장될 WorkspaceMember 검증
        assertEquals(workspace, savedMember.getWorkspaces());
        assertEquals(member, savedMember.getUser());
        assertEquals(MemberRole.MEMBER, savedMember.getRole());

        // 초대 엔티티 상태 변경 검증
        assertEquals(InviteStatus.ACCEPTED, invite.getStatus());

        // 반환 DTO 검증
        assertEquals(WORKSPACE_ID, response.workspaceId());
        assertEquals("취업 준비", response.workspaceName());
        assertEquals(InviteStatus.ACCEPTED, response.status());

    }

    @Test
    @DisplayName("INV-005·INV-010 만료된 초대는 수락할 수 없다")
    void acceptInvitation_expired() {
        String token = "expired-token";
        Workspaces workspace = mock(Workspaces.class);
        User inviter = mock(User.class);
        WorkspaceInvite invitation = new WorkspaceInvite(
                workspace,
                "member@test.com",
                token,
                inviter,
                LocalDateTime.now().minusMinutes(1)
        );

        when(workspaceInviteRepository.findByToken(token))
                .thenReturn(Optional.of(invitation));

        CustomException exception = assertThrows(
                CustomException.class,
                () -> inviteService.acceptInvitation(token, "member@test.com")
        );

        assertEquals(HttpStatus.GONE, exception.getStatus());
        verifyNoInteractions(userRepository, workspaceMemberRepository);
    }

    @Test
    @DisplayName("INV-006·INV-012 존재하지 않는 초대 토큰은 수락할 수 없다")
    void acceptInvitation_tokenNotFound() {
        String token = "unknown-token";
        when(workspaceInviteRepository.findByToken(token))
                .thenReturn(Optional.empty());

        CustomException exception = assertThrows(
                CustomException.class,
                () -> inviteService.acceptInvitation(token, "member@test.com")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verifyNoInteractions(userRepository, workspaceMemberRepository);
    }

    @Test
    @DisplayName("INV-011 이미 처리된 초대는 다시 수락할 수 없다")
    void acceptInvitation_alreadyProcessed() {
        String token = "accepted-token";
        Workspaces workspace = mock(Workspaces.class);
        User inviter = mock(User.class);
        WorkspaceInvite invitation = new WorkspaceInvite(
                workspace,
                "member@test.com",
                token,
                inviter,
                LocalDateTime.now().plusHours(1)
        );
        invitation.accept();

        when(workspaceInviteRepository.findByToken(token))
                .thenReturn(Optional.of(invitation));

        CustomException exception = assertThrows(
                CustomException.class,
                () -> inviteService.acceptInvitation(token, "member@test.com")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verifyNoInteractions(userRepository, workspaceMemberRepository);
    }

    @Test
    @DisplayName("INV-009 초대받은 이메일과 다른 사용자는 초대를 수락할 수 없다")
    void acceptInvitation_byDifferentUser() {
        String token = "invite-token";
        Workspaces workspace = mock(Workspaces.class);
        User inviter = mock(User.class);
        User requester = mock(User.class);
        WorkspaceInvite invitation = new WorkspaceInvite(
                workspace,
                "member@test.com",
                token,
                inviter,
                LocalDateTime.now().plusHours(1)
        );

        when(workspaceInviteRepository.findByToken(token))
                .thenReturn(Optional.of(invitation));
        when(userRepository.findByEmail("other@test.com"))
                .thenReturn(Optional.of(requester));
        when(requester.getEmail()).thenReturn("other@test.com");

        CustomException exception = assertThrows(
                CustomException.class,
                () -> inviteService.acceptInvitation(token, "other@test.com")
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verifyNoInteractions(workspaceMemberRepository);
    }

    @Test
    @DisplayName("INV-013 이미 워크스페이스 멤버인 사용자는 초대를 수락할 수 없다")
    void acceptInvitation_existingMember() {
        String token = "invite-token";
        String memberEmail = "member@test.com";
        Workspaces workspace = mock(Workspaces.class);
        User inviter = mock(User.class);
        User member = mock(User.class);
        WorkspaceInvite invitation = new WorkspaceInvite(
                workspace,
                memberEmail,
                token,
                inviter,
                LocalDateTime.now().plusHours(1)
        );

        when(workspaceInviteRepository.findByToken(token))
                .thenReturn(Optional.of(invitation));
        when(userRepository.findByEmail(memberEmail))
                .thenReturn(Optional.of(member));
        when(member.getEmail()).thenReturn(memberEmail);
        when(member.getId()).thenReturn(2L);
        when(workspace.getId()).thenReturn(WORKSPACE_ID);
        when(workspaceMemberRepository.existsByWorkspacesIdAndUserId(WORKSPACE_ID, 2L))
                .thenReturn(true);

        CustomException exception = assertThrows(
                CustomException.class,
                () -> inviteService.acceptInvitation(token, memberEmail)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verify(workspaceMemberRepository, never()).save(any(WorkspaceMember.class));
    }

}
