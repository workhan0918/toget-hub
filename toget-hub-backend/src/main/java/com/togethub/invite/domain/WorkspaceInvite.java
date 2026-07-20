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
public class WorkSpaceInvite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workspace_id", nullable = false)
    private Workspaces workspaces;

    @Column(nullable = false)
    private String email;

    // 초대 링크에 들어갈 랜덤 토큰. UUID 정도의 길이를 가정
    @Column(nullable = false, unique = true)
    private String token;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invited_by", nullable = false)
    private User invitedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InviteStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public WorkSpaceInvite(Workspaces workspaces, String email, String token, User invitedBy, LocalDateTime expiresAt) {
        this.workspaces = workspaces;
        this.email = email;
        this.token = token;
        this.invitedBy = invitedBy;
        this.status = InviteStatus.PENDING;
        this.expiresAt = expiresAt;
    }

    public void accept() {
        this.status = InviteStatus.ACCEPTED;
    }
}