package com.togethub.task.repository;

import com.togethub.task.domain.Task;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    // 특정 프로젝트에 속한 태스크 목록 조회
    @EntityGraph(attributePaths = "labels")
    List<Task> findByProjectId(Long projectId);

    @Query("""
            select t.statusId as statusId, count(t.id) as taskCount
            from Task t
            where t.projectId = :projectId
            group by t.statusId
            """)
    List<StatusTaskCount> countTasksByStatus(@Param("projectId") Long projectId);

    @Query("""
            select t.assigneeId as assigneeId, count(t.id) as taskCount
            from Task t
            where t.projectId = :projectId
              and t.assigneeId is not null
            group by t.assigneeId
            """)
    List<AssigneeTaskCount> countTasksByAssignee(@Param("projectId") Long projectId);

    @Query("""
            select t
            from Task t
            where t.projectId = :projectId
              and t.dueDate >= :from
              and t.dueDate <= :to
            order by t.dueDate asc, t.id asc
            """)
    List<Task> findDueSoonTasks(
            @Param("projectId") Long projectId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );
    interface StatusTaskCount {
        Long getStatusId();
        long getTaskCount();
    }

    interface AssigneeTaskCount {
        Long getAssigneeId();
        long getTaskCount();
    }

    // 특정 프로젝트 + 상태로 필터링된 태스크 목록 조회
    @EntityGraph(attributePaths = "labels")
    List<Task> findByProjectIdAndStatusId(Long projectId, Long statusId);
}
