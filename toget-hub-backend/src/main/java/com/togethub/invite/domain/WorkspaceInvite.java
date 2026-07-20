package com.togethub.invite.domain;

import com.togethub.auth.domain.User;
import com.togethub.workspaces.domain.Workspaces;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "workspace_invites")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkspaceInvite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workspace_id", nullable = false)
    private Workspaces workspaces;

    @Column(name = "invited_email", nullable = false)
    private String invitedEmail;

    @Column(nullable = false, unique = true)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InviteStatus status;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public WorkspaceInvite(Workspaces workspaces, String invitedEmail, String token, LocalDateTime expiresAt) {
        this.workspaces = workspaces;
        this.invitedEmail = invitedEmail;
        this.token = token;
        this.status = InviteStatus.PENDING;
        this.expiresAt = expiresAt;
    }

    public void accept() {
        this.status = InviteStatus.ACCEPTED;
    }
}