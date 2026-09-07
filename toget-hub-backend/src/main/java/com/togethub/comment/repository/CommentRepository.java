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

    Optional<Comment> findByIdAndTaskId(Long commentId, Long taskId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from Comment c where c.task.projectId = :projectId")
    void deleteAllByProjectId(@Param("projectId") Long projectId);
}
