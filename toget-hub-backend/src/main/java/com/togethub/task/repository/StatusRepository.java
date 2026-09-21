package com.togethub.task.repository;

import com.togethub.task.domain.Status;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StatusRepository extends JpaRepository<Status, Long> {
    List<Status> findByProjectIdOrderByPosition(Long projectId);
    Optional<Status> findFirstByProjectIdOrderByIdAsc(Long projectId);
    Optional<Status> findFirstByProjectIdAndNameOrderByIdAsc(Long projectId, String name);
    boolean existsByIdAndProjectId(Long id, Long projectId);
}
