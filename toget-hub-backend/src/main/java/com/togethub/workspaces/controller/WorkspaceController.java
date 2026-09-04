package com.togethub.workspaces.controller;

import com.togethub.workspaces.dto.request.WorkspaceCreateRequest;
import com.togethub.workspaces.dto.response.WorkspaceDetailResponse;
import com.togethub.workspaces.dto.response.WorkspaceResponse;
import com.togethub.workspaces.service.WorkspaceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workspaces")
@RequiredArgsConstructor
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    // CREATE
    @PostMapping
    public ResponseEntity<WorkspaceResponse> create(
            @Valid @RequestBody WorkspaceCreateRequest request,
            Authentication authentication
            ) {
        WorkspaceResponse response = workspaceService.create(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // READ
    @GetMapping
    public ResponseEntity<List<WorkspaceResponse>> getMyWorkpsaces(
            Authentication authentication
    ) {
        return ResponseEntity.ok(workspaceService.getMyWorkspaces(authentication.getName()));
    }

    @GetMapping("/{workspaceId}")
    public ResponseEntity<WorkspaceDetailResponse> getDetail(
            @PathVariable Long workspaceId,
            Authentication authentication
    ) {
        WorkspaceDetailResponse response = workspaceService.getDetail(
                workspaceId,
                authentication.getName()
        );

        return ResponseEntity.ok(response);
    }
}
