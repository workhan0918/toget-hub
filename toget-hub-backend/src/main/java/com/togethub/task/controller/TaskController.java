package com.togethub.task.controller;

import com.togethub.task.dto.request.TaskCreateRequest;
import com.togethub.task.dto.request.TaskUpdateRequest;
import com.togethub.task.dto.response.TaskResponse;
import com.togethub.task.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    // [C] POST /api/v1/tasks
    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @RequestHeader(value = "X-USER-ID", defaultValue = "1") Long creatorId,
            @RequestBody TaskCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.createTask(creatorId, request));
    }

    // [R] GET /api/v1/tasks/{taskId}
    @GetMapping("/{taskId}")
    public ResponseEntity<TaskResponse> getTask(@PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.getTask(taskId));
    }

    // [R] GET /api/v1/tasks?projectId={projectId}
    @GetMapping
    public ResponseEntity<List<TaskResponse>> getTasksByProject(@RequestParam Long projectId) {
        return ResponseEntity.ok(taskService.getTasksByProject(projectId));
    }

    // [U] PUT /api/v1/tasks/{taskId}
    @PutMapping("/{taskId}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long taskId,
            @RequestBody TaskUpdateRequest request
    ) {
        return ResponseEntity.ok(taskService.updateTask(taskId, request));
    }

    // [D] DELETE /api/v1/tasks/{taskId}
    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long taskId) {
        taskService.deleteTask(taskId);
        return ResponseEntity.noContent().build();
    }
}