package com.togethub.task.repository;

import com.togethub.task.domain.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    // 특정 프로젝트에 속한 태스크 목록 조회
    List<Task> findByProjectId(Long projectId);

    @Query("""
            select t.statusId as statusId, count(t.id) as taskCount
            from Task t
            where t.projectId = :projectId
            group by t.statusId
            """)
    List<StatusTaskCount> countTasksByStatus(@Param("projectId") Long projectId);

    interface StatusTaskCount {
        Long getStatusId();
        long getTaskCount();
    }

    // 특정 프로젝트 + 상태로 필터링된 태스크 목록 조회
    List<Task> findByProjectIdAndStatusId(Long projectId, Long statusId);
}
