package com.togethub.invite.repository;

import com.togethub.invite.domain.InviteStatus;
import com.togethub.invite.domain.WorkspaceInvite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface WorkspaceInviteRepository extends JpaRepository<WorkspaceInvite, Long> {

    boolean existsByWorkspacesIdAndEmailIgnoreCaseAndStatusAndExpiresAtAfter(
            Long workspaceId,
            String email,
            InviteStatus status,
            LocalDateTime now
    );

    Optional<WorkspaceInvite> findByToken(String token);
}
