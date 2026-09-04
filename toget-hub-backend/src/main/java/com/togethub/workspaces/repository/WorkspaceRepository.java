package com.togethub.workspaces.repository;

import com.togethub.workspaces.domain.Workspaces;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkspaceRepository extends JpaRepository<Workspaces, Long> {
}
