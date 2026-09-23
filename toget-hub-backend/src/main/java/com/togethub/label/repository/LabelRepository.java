package com.togethub.label.repository;

import com.togethub.label.domain.Label;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface LabelRepository extends JpaRepository<Label, Long> {
    List<Label> findByProjectIdOrderByIdAsc(Long projectId);

    @Query("select l from Label l where l.project.id = :projectId and l.id in :labelIds")
    List<Label> findAllInProject(
            @Param("projectId") Long projectId,
            @Param("labelIds") Collection<Long> labelIds
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "delete from task_labels where label_id = :labelId", nativeQuery = true)
    void deleteTaskLinks(@Param("labelId") Long labelId);
}
