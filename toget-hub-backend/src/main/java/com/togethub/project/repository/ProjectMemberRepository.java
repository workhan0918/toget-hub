package com.togethub.project.repository;

import com.togethub.project.domain.ProjectMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {
    List<ProjectMember> findByProjectId(Long projectId);
    Optional<ProjectMember> findByProjectIdAndUserId(Long projectId, Long userId);
    boolean existsByProjectIdAndUserId(Long projectId, Long userId);
    boolean existsByProjectIdAndUserEmail(Long projectId, String email);

    @Query("""
            select pm
            from ProjectMember pm
            join fetch pm.user
            where pm.project.id = :projectId
            order by pm.joinedAt asc, pm.id asc
            """)
    List<ProjectMember> findByProjectIdWithUser(@Param("projectId") Long projectId);

    List<ProjectMember> findAllByProjectWorkspaceIdAndUserId(
            Long workspaceId,
            Long userId
    );
}
