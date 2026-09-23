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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

@Service
public class InviteService {

    private static final long INVITE_VALIDITY_HOURS = 24;

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final WorkspaceInviteRepository workspaceInviteRepository;
    private final UserRepository userRepository;
    private final GmailInviteMailService gmailInviteMailService;
    private final String frontendUrl;

    public InviteService(
            WorkspaceRepository workspaceRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            WorkspaceInviteRepository workspaceInviteRepository,
            UserRepository userRepository,
            GmailInviteMailService gmailInviteMailService,
            @Value("${app.frontend-url}") String frontendUrl
    ) {
        this.workspaceRepository = workspaceRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.workspaceInviteRepository = workspaceInviteRepository;
        this.userRepository = userRepository;
        this.gmailInviteMailService = gmailInviteMailService;
        this.frontendUrl = removeTrailingSlash(frontendUrl);
    }

    @Transactional
    public InviteCreateResponse createInvitation(
            Long workspaceId,
            String requesterEmail,
            InviteCreateRequest request
    ) {
        Workspaces workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "워크스페이스를 찾을 수 없습니다."));

        User inviter = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new CustomException(HttpStatus.UNAUTHORIZED, "사용자를 찾을 수 없습니다."));

        requireOwner(workspace, requesterEmail);

        String recipientEmail = request.email().trim().toLowerCase(Locale.ROOT);
        LocalDateTime now = LocalDateTime.now();

        if (workspaceMemberRepository.existsByWorkspacesIdAndUserEmailIgnoreCase(workspaceId, recipientEmail)) {
            throw new CustomException(HttpStatus.CONFLICT, "이미 워크스페이스에 참여 중인 사용자입니다.");
        }

        WorkspaceInvite existing = workspaceInviteRepository.findFirstByWorkspacesIdAndEmailIgnoreCaseAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                workspaceId,
                recipientEmail,
                InviteStatus.PENDING,
                now
        ).orElse(null);

        if (existing != null && existing.getSendCount() >= 3) {
            throw new CustomException(HttpStatus.TOO_MANY_REQUESTS, "이 초대는 최대 3회까지 발송할 수 있습니다. 만료 후 다시 초대해 주세요.");
        }

        WorkspaceInvite invitation = existing;
        if (invitation == null) {
            invitation = new WorkspaceInvite(
                    workspace,
                    recipientEmail,
                    UUID.randomUUID().toString(),
                    inviter,
                    now.plusHours(INVITE_VALIDITY_HOURS)
            );
            workspaceInviteRepository.save(invitation);
        }
        String inviteUrl = frontendUrl + "/invitations/" + invitation.getToken();

        gmailInviteMailService.sendInvitation(
                recipientEmail,
                workspace.getName(),
                inviteUrl,
                invitation.getToken(),
                invitation.getExpiresAt()
        );
        invitation.markSent();

        return new InviteCreateResponse(inviteUrl, invitation.getToken(), invitation.getExpiresAt());
    }

    // accept
    @Transactional
    public InviteAcceptResponse acceptInvitation(
        String token,
        String requesterEmail
    ) {
        WorkspaceInvite invitation = workspaceInviteRepository.findByToken(token)
                .orElseThrow( () -> new CustomException(
                        HttpStatus.NOT_FOUND,
                        "초대 정보를 찾을 수 없습니다."
                ));

        if (invitation.getStatus() != InviteStatus.PENDING) {
            throw new CustomException(
                    HttpStatus.CONFLICT,
                    "이미 처리된 초대링크입니다."
            );
        }

        if (!invitation.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new CustomException(
                    HttpStatus.GONE,
                    "만료된 초대링크입니다."
            );
        }

        User user = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.UNAUTHORIZED,
                        "사용자를 찾을 수 없습니다."
                ));

        if (!invitation.getEmail().equalsIgnoreCase(user.getEmail())) {
            throw new CustomException(
                    HttpStatus.FORBIDDEN,
                    "초대받은 사용자만 수락할 수 있습니다."
            );
        }

        Workspaces workspace = invitation.getWorkspaces();

        if (workspaceMemberRepository.existsByWorkspacesIdAndUserId(
                workspace.getId(),
                user.getId()
        )) {
            throw new CustomException(
                    HttpStatus.CONFLICT,
                    "이미 워크스페이스에 참여 중인 사용자입니다."
            );
        }

        WorkspaceMember member = new WorkspaceMember(
                invitation.getWorkspaces(),
                user,
                MemberRole.MEMBER
        );

        workspaceMemberRepository.save(member);
        invitation.accept();

        return new InviteAcceptResponse(
                workspace.getId(),
                workspace.getName(),
                invitation.getStatus()
        );
    }

    private void requireOwner(Workspaces workspace, String requesterEmail) {
        if (!workspace.getOwner().getEmail().equals(requesterEmail)) {
            throw new CustomException(HttpStatus.FORBIDDEN, "관리자만 멤버를 초대할 수 있습니다.");
        }
    }

    private String removeTrailingSlash(String value) {
        if (value.endsWith("/")) {
            return value.substring(0, value.length() - 1);
        }
        return value;
    }
}
