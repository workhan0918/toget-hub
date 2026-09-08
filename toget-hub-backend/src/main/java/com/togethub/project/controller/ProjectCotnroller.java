package com.togethub.project.controller;

import com.togethub.project.dto.request.ProjectCreateRequest;
import com.togethub.project.dto.request.ProjectUpdateRequest;
import com.togethub.project.dto.response.ProjectResponse;
import com.togethub.project.service.ProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ProjectCotnroller {

    private final ProjectService projectService;

    // PROJ-01 생성
    @PostMapping("/api/v1/workspaces/{workspaceId}/projects")
    public ResponseEntity<ProjectResponse> create(
            @PathVariable Long workspaceId,
            @Valid @RequestBody ProjectCreateRequest request,
            Authentication authentication
            ) {
        ProjectResponse response = projectService.create(workspaceId, authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/v1/workspaces/{workspaceId}/projects")
    public ResponseEntity<List<ProjectResponse>> getByWorkspace(@PathVariable Long workspaceId) {
        return ResponseEntity.ok(projectService.getByWorkspace(workspaceId));
    }

    @GetMapping("/api/v1/projects/{projectId}")
    public ResponseEntity<ProjectResponse> getDetail(@PathVariable Long projectId) {
        return ResponseEntity.ok(projectService.getDetail(projectId));
    }

    // PROJ-02 수정
    @PutMapping("/api/v1/projects/{projectId}")
    public ResponseEntity<ProjectResponse> update(
            @PathVariable Long projectId,
            @Valid @RequestBody ProjectUpdateRequest request,
            Authentication authentication
            ) {
        return ResponseEntity.ok(projectService.update(projectId, authentication.getName(), request));
    }

    // PROJ-03 삭제
    @DeleteMapping("/api/v1/projects/{projectId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        projectService.delete(projectId, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
