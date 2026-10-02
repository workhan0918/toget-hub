package com.togethub.comment.repository;

import com.togethub.comment.domain.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @Query("""
            select c
            from Comment c
            join fetch c.user
            left join fetch c.parent
            where c.task.id = :taskId
            order by c.createdAt asc, c.id asc
            """)
    List<Comment> findAllWithAuthorAndParentByTaskId(@Param("taskId") Long taskId);

    @Query("""
            select c.task.id as taskId, count(c.id) as commentCount
            from Comment c
            where c.task.projectId = :projectId
            group by c.task.id
            """)
    List<TaskCommentCount> countByProjectId(@Param("projectId") Long projectId);

    Optional<Comment> findByIdAndTaskId(Long commentId, Long taskId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Comment c where c.task.projectId = :projectId")
    void deleteAllByProjectId(@Param("projectId") Long projectId);

    @Modifying(flushAutomatically = true)
    @Query("delete from Comment c where c.task.id = :taskId")
    void deleteAllByTaskId(@Param("taskId") Long taskId);

    @Modifying(flushAutomatically = true)
    @Query("delete from Comment c where c.task.id in :taskIds")
    void deleteAllByTaskIds(@Param("taskIds") List<Long> taskIds);

    interface TaskCommentCount {
        Long getTaskId();
        Long getCommentCount();
    }
}
