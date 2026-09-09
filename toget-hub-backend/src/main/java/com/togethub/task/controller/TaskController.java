package com.togethub.task.controller;

import com.togethub.task.dto.request.TaskCreateRequest;
import com.togethub.task.dto.request.TaskStatusUpdateRequest;
import com.togethub.task.dto.request.TaskUpdateRequest;
import com.togethub.task.dto.response.TaskDetailResponse;
import com.togethub.task.dto.response.TaskResponse;
import com.togethub.task.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    // B-06
    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @PathVariable Long projectId,
            @RequestHeader(value = "X-USER-ID", defaultValue = "1") Long creatorId,
            @RequestBody TaskCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.createTask(projectId, creatorId, request));
    }

    // B-08
    @GetMapping("/{taskId}")
    public ResponseEntity<TaskDetailResponse> getTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId
    ) {
        return ResponseEntity.ok(taskService.getTask(projectId, taskId));
    }

    // B-07
    @GetMapping
    public ResponseEntity<List<TaskResponse>> getTasksByProject(@PathVariable Long projectId) {
        return ResponseEntity.ok(taskService.getTasksByProject(projectId));
    }

    // B-09
    @PutMapping("/{taskId}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @RequestBody TaskUpdateRequest request
    ) {
        return ResponseEntity.ok(taskService.updateTask(projectId, taskId, request));
    }

    // B-10
    @PatchMapping("/{taskId}/status")
    public ResponseEntity<TaskResponse> changeStatus(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @RequestBody TaskStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(taskService.changeStatus(projectId, taskId, request));
    }

    // B-11
    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @RequestHeader(value = "X-USER-ID", defaultValue = "1") Long requesterId
    ) {
        taskService.deleteTask(projectId, taskId, requesterId);
        return ResponseEntity.noContent().build();
    }
}
