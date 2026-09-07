package com.togethub.task.domain;

import com.togethub.common.domain.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "tasks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Task extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // 태스크 PK

    @Column(nullable = false)
    private Long projectId; // 프로젝트 FK

    @Column(nullable = false)
    private Long creatorId; // 작성자 회원 FK

    private Long assigneeId; // 담당자 회원 FK (Null 허용)

    @Column(nullable = false, length = 100)
    private String title; // 태스크 제목

    @Column(columnDefinition = "TEXT")
    private String description; // 태스크 내용

    @Column(nullable = false)
    private Long statusId; // 태스크 상태 FK

    private LocalDateTime dueDate; // 마감 기한

    // 태스크 수정 메서드 (더티 체킹 활용)
    public void update(String title, String description, Long assigneeId, Long statusId, LocalDateTime dueDate) {
        this.title = title;
        this.description = description;
        this.assigneeId = assigneeId;
        this.statusId = statusId;
        this.dueDate = dueDate;
    }

    // 태스크 상태만 변경 (칸반 드래그앤드롭 등)
    public void changeStatus(Long statusId) {
        this.statusId = statusId;
    }
}