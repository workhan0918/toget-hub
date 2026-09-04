package com.togethub.task.service;

import com.togethub.task.domain.Task;
import com.togethub.task.dto.request.TaskCreateRequest;
import com.togethub.task.dto.request.TaskUpdateRequest;
import com.togethub.task.dto.response.TaskResponse;
import com.togethub.task.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TaskService {

    private final TaskRepository taskRepository;

    // [C] Create - 태스크 생성
    @Transactional
    public TaskResponse createTask(Long creatorId, TaskCreateRequest request) {
        // Record 적용으로 인해 request.getDueDate() -> request.dueDate()로 변경
        LocalDateTime finalDueDate = (request.dueDate() != null)
                ? request.dueDate()
                : LocalDateTime.now();

        Task task = Task.builder()
                .projectId(request.projectId())         // getProjectId() -> projectId()
                .creatorId(creatorId)
                .assigneeId(request.assigneeId())       // getAssigneeId() -> assigneeId()
                .title(request.title())                 // getTitle() -> title()
                .description(request.description())     // getDescription() -> description()
                .statusId(request.statusId())           // getStatusId() -> statusId()
                .dueDate(finalDueDate)
                .build();

        return TaskResponse.from(taskRepository.save(task));
    }

    // [R] Read - 단건 상세 조회
    public TaskResponse getTask(Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("해당 태스크를 찾을 수 없습니다. id=" + taskId));
        return TaskResponse.from(task);
    }

    // [R] Read - 프로젝트별 태스크 전체 조회
    public List<TaskResponse> getTasksByProject(Long projectId) {
        List<Task> tasks = taskRepository.findByProjectId(projectId);

        return java.util.stream.IntStream.range(0, tasks.size())
                .mapToObj(i -> TaskResponse.of(tasks.get(i), (long) (i + 1)))
                .toList();
    }

    // [U] Update - 태스크 수정
    @Transactional
    public TaskResponse updateTask(Long taskId, TaskUpdateRequest request) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("해당 태스크를 찾을 수 없습니다. id=" + taskId));

        // Record 적용으로 인해 Getter 메서드 호출명 변경
        task.update(
                request.title(),
                request.description(),
                request.assigneeId(),
                request.statusId(),
                request.dueDate()
        );

        return TaskResponse.from(task);
    }

    // [D] Delete - 태스크 삭제
    @Transactional
    public void deleteTask(Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("해당 태스크를 찾을 수 없습니다. id=" + taskId));
        taskRepository.delete(task);
    }
}