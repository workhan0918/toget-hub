package com.togethub.invite.repository;

import com.togethub.invite.domain.InviteStatus;
import com.togethub.invite.domain.WorkspaceInvite;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface WorkspaceInviteRepository extends JpaRepository<WorkspaceInvite, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<WorkspaceInvite> findFirstByWorkspacesIdAndEmailIgnoreCaseAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
            Long workspaceId,
            String email,
            InviteStatus status,
            LocalDateTime now
    );

    Optional<WorkspaceInvite> findByToken(String token);

    @Modifying
    @Query("delete from WorkspaceInvite i where i.workspaces.id = :workspaceId")
    int deleteByWorkspaceId(@Param("workspaceId") Long workspaceId);
}
