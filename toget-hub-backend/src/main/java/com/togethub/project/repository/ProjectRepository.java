package com.togethub.project.repository;

import com.togethub.project.domain.Project;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByWorkspaceId(Long workspaceId);

    // 워크스페이스 삭제시 하위 프로젝트 1개 이상이면 삭제 불가
    long countByWorkspaceId(Long workspaceId);
}
