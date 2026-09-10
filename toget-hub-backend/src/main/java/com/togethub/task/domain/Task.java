package com.togethub.task.domain;

import com.togethub.common.domain.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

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

    @Column(nullable = false, length = 300)
    private String title; // 태스크 제목

    @Column(columnDefinition = "TEXT")
    private String description; // 태스크 내용

    @Column(nullable = false)
    private Long statusId; // 태스크 상태 FK

    private LocalDate dueDate; // 마감 기한

    @Column(nullable = false, columnDefinition = "integer default 0")
    private int position; // 칸반 보드 카드 순서 (기본값 0)

    // 태스크 수정 메서드 (더티 체킹 활용)
    public void update(String title, String description, Long assigneeId, Long statusId, LocalDate dueDate) {
        this.title = title;
        this.description = description;
        this.assigneeId = assigneeId;
        if (statusId != null) {
            this.statusId = statusId;
        }
        this.dueDate = dueDate;
    }

    // 태스크 상태 + 칸반 카드 순서 변경 (드래그앤드롭)
    public void changeStatus(Long statusId, Integer position) {
        if (statusId != null) {
            this.statusId = statusId;
        }
        if (position != null) {
            this.position = position;
        }
    }
}