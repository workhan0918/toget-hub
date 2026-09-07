package com.togethub.task.repository;

import com.togethub.task.domain.Status;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StatusRepository extends JpaRepository<Status, Long> {
    List<Status> findByProjectIdOrderByPosition(Long projectId);
}
