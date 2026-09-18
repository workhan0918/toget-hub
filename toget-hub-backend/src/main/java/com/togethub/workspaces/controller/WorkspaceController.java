package com.togethub.workspaces.controller;

import com.togethub.workspaces.dto.request.WorkSpaceUpdateRequest;
import com.togethub.workspaces.dto.request.WorkspaceCreateRequest;
import com.togethub.workspaces.dto.response.WorkspaceDetailResponse;
import com.togethub.workspaces.dto.response.WorkspaceResponse;
import com.togethub.workspaces.dto.response.WorkspaceUpdateResponse;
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

    // W-01 워크스페이스 생성
    @PostMapping
    public ResponseEntity<WorkspaceResponse> create(
            @Valid @RequestBody WorkspaceCreateRequest request,
            Authentication authentication
    ) {
        WorkspaceResponse response = workspaceService.create(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // W-02 워크스페이스 목록 조회
    @GetMapping
    public ResponseEntity<List<WorkspaceResponse>> getMyWorkspaces(
            Authentication authentication
    ) {
        return ResponseEntity.ok(workspaceService.getMyWorkspaces(authentication.getName()));
    }

    // W-03 워크스페이스 상세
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

    // W-04 워크스페이스 수정
    @PutMapping("/{workspaceId}")
    public ResponseEntity<WorkspaceUpdateResponse> update(
            @PathVariable Long workspaceId,
            @Valid @RequestBody WorkSpaceUpdateRequest request,
            Authentication authentication
    ) {
        WorkspaceUpdateResponse response = workspaceService.update(
                workspaceId,
                authentication.getName(),
                request
        );

        return ResponseEntity.ok(response);
    }

    // W-05 워크스페이스 삭제
    @DeleteMapping("/{workspaceId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long workspaceId,
            Authentication authentication
    ) {
        workspaceService.delete(
                workspaceId,
                authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }

    // WM-02 멤버 추방
    @DeleteMapping("/{workspaceId}/members/{userId}")
    public ResponseEntity<Void> deleteMember(
            @PathVariable Long workspaceId,
            @PathVariable Long userId,
            Authentication authentication
    ) {
        workspaceService.removeMember(
                workspaceId,
                userId,
                authentication.getName()
        );
        return ResponseEntity.noContent().build();
    }
}
