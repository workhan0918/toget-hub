package com.togethub.invite.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.exception.CustomException;
import com.togethub.invite.domain.InviteStatus;
import com.togethub.invite.domain.WorkspaceInvite;
import com.togethub.invite.dto.request.InviteCreateRequest;
import com.togethub.invite.dto.response.InviteCreateResponse;
import com.togethub.invite.repository.WorkspaceInviteRepository;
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
        when(workspaceInviteRepository.existsByWorkspacesIdAndEmailIgnoreCaseAndStatusAndExpiresAtAfter(
                org.mockito.ArgumentMatchers.eq(WORKSPACE_ID),
                org.mockito.ArgumentMatchers.eq("member@test.com"),
                org.mockito.ArgumentMatchers.eq(InviteStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(false);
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
        assertFalse(response.inviteUrl().contains("//invitations"));

        verify(gmailInviteMailService).sendInvitation(
                "member@test.com",
                "취업 준비",
                response.inviteUrl(),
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
        verify(gmailInviteMailService, never()).sendInvitation(any(), any(), any(), any());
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
        verify(gmailInviteMailService, never()).sendInvitation(any(), any(), any(), any());
    }

    @Test
    @DisplayName("INV-01 아직 유효한 초대가 있으면 중복 초대할 수 없다")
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
        when(workspaceInviteRepository.existsByWorkspacesIdAndEmailIgnoreCaseAndStatusAndExpiresAtAfter(
                org.mockito.ArgumentMatchers.eq(WORKSPACE_ID),
                org.mockito.ArgumentMatchers.eq("member@test.com"),
                org.mockito.ArgumentMatchers.eq(InviteStatus.PENDING),
                any(LocalDateTime.class)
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
        verify(gmailInviteMailService, never()).sendInvitation(any(), any(), any(), any());
    }
}
