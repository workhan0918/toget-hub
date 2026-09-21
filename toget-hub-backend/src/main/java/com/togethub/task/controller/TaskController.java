package com.togethub.task.controller;

import com.togethub.task.dto.request.TaskBulkDeleteRequest;
import com.togethub.task.dto.request.TaskCreateRequest;
import com.togethub.task.dto.request.TaskStatusUpdateRequest;
import com.togethub.task.dto.request.TaskUpdateRequest;
import com.togethub.task.dto.response.TaskDetailResponse;
import com.togethub.task.dto.response.TaskResponse;
import com.togethub.task.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    // TK-01
    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @PathVariable Long projectId,
            @Valid @RequestBody TaskCreateRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.createTask(projectId, authentication.getName(), request));
    }

    // TK-03
    @GetMapping("/{taskId}")
    public ResponseEntity<TaskDetailResponse> getTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(taskService.getTask(projectId, taskId, authentication.getName()));
    }

    // TK-02
    @GetMapping
    public ResponseEntity<List<TaskResponse>> getTasksByProject(
            @PathVariable Long projectId,
            @RequestParam(required = false) String status,
            Authentication authentication
    ) {
        return ResponseEntity.ok(taskService.getTasksByProject(projectId, status, authentication.getName()));
    }

    // TK-04
    @PutMapping("/{taskId}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @Valid @RequestBody TaskUpdateRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(taskService.updateTask(projectId, taskId, authentication.getName(), request));
    }

    // TK-05
    @PatchMapping("/{taskId}/status")
    public ResponseEntity<TaskResponse> changeStatus(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @Valid @RequestBody TaskStatusUpdateRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(taskService.changeStatus(projectId, taskId, authentication.getName(), request));
    }

    // TK-06
    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            Authentication authentication
    ) {
        taskService.deleteTask(projectId, taskId, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    // TK-08
    @DeleteMapping
    public ResponseEntity<Void> deleteTasks(
            @PathVariable Long projectId,
            @Valid @RequestBody TaskBulkDeleteRequest request,
            Authentication authentication
    ) {
        taskService.deleteTasks(
                projectId,
                authentication.getName(),
                request
        );

        return ResponseEntity.noContent().build();
    }
}
