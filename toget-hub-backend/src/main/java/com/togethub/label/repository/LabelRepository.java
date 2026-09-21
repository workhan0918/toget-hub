package com.togethub.label.repository;

import com.togethub.label.domain.Label;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LabelRepository extends JpaRepository<Label, Long> {
    List<Label> findByProjectIdOrderByIdAsc(Long projectId);
}
