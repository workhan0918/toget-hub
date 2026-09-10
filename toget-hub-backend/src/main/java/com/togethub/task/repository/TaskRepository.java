package com.togethub.task.repository;

import com.togethub.task.domain.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    // 특정 프로젝트에 속한 태스크 목록 조회
    List<Task> findByProjectId(Long projectId);

    // 특정 프로젝트 + 상태로 필터링된 태스크 목록 조회
    List<Task> findByProjectIdAndStatusId(Long projectId, Long statusId);
}