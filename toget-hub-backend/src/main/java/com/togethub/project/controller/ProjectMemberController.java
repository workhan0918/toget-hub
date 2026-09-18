package com.togethub.project.controller;

import com.togethub.project.dto.request.ProjectMemberAddRequest;
import com.togethub.project.dto.response.ProjectMemberResponse;
import com.togethub.project.service.ProjectMemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/projects/{projectId}/members")
public class ProjectMemberController {

    private final ProjectMemberService projectMemberService;

    // PROJ-06 프로젝트 멤버 추가
    @PostMapping
    public ResponseEntity<ProjectMemberResponse> addMember(
            @PathVariable Long projectId,
            @Valid @RequestBody ProjectMemberAddRequest request,
            Authentication authentication
    ) {
        ProjectMemberResponse response = projectMemberService.addMember(
                projectId,
                authentication.getName(),
                request
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // PROJ-07 프로젝트 멤버 조회
    @GetMapping
    public ResponseEntity<List<ProjectMemberResponse>> getMembers(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                projectMemberService.getMembers(projectId, authentication.getName())
        );
    }

    // PROJ-08 멤버 추방
    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> memberDelete(
            @PathVariable Long userId,
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        projectMemberService.removeMember(
                projectId,
                authentication.getName(),
                userId
        );

        return ResponseEntity.noContent().build();
    }
}
