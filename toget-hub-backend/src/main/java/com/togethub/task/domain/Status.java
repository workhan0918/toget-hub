package com.togethub.task.domain;

import com.togethub.common.domain.BaseTimeEntity;
import com.togethub.project.domain.Project;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "statuses")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Status extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(name = "color_code", nullable = false, length = 7)
    private String colorCode;

    @Column(name = "is_system_default", nullable = false)
    private boolean systemDefault;

    @Column(nullable = false, columnDefinition = "integer default 0")
    private int position;

    public Status(Project project, String name, String colorCode, boolean systemDefault, int position) {
        this.project = project;
        this.name = name;
        this.colorCode = colorCode;
        this.systemDefault = systemDefault;
        this.position = position;
    }

    private void rename(String name, String colorCode) {
        this.name = name;
        this.colorCode = colorCode;
    }
}
