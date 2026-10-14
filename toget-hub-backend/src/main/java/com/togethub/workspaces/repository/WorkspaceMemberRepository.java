package com.togethub.workspaces.repository;

import com.togethub.workspaces.domain.WorkspaceMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkspaceMemberRepository extends JpaRepository<WorkspaceMember, Long> {
    @Query("""
            select wm
            from WorkspaceMember wm
            join fetch wm.workspaces w
            join fetch w.owner
            where wm.user.id = :userId
            order by w.createdAt desc
            """)
    List<WorkspaceMember> findAllWithWorkspaceByUserId(@Param("userId") Long userId);

    @Query("""
            select wm
            from WorkspaceMember wm
            join fetch wm.user
            where wm.workspaces.id = :workspaceId
            order by wm.joinedAt asc
            """)
    List<WorkspaceMember> findAllWithUserByWorkspaceId(@Param("workspaceId") Long workspaceId);

    List<WorkspaceMember> findByWorkspacesId(Long workspaceId);
    Optional<WorkspaceMember> findByWorkspacesIdAndUserId(Long workspaceId, Long userId);
    boolean existsByWorkspacesIdAndUserId(Long workspaceId, Long userId);
    boolean existsByWorkspacesIdAndUserEmailIgnoreCase(Long workspaceId, String email);
}
