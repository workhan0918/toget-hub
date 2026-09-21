package com.togethub.label.controller;

import com.togethub.label.dto.request.LabelCreateRequest;
import com.togethub.label.dto.request.LabelUpdateRequest;
import com.togethub.label.dto.response.LabelResponse;
import com.togethub.label.service.LabelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/labels")
@RequiredArgsConstructor
public class LabelController {

    private final LabelService labelService;

    // LABEL-01 라벨 생성
    @PostMapping
    public ResponseEntity<LabelResponse> create(
            @PathVariable Long projectId,
            @Valid @RequestBody LabelCreateRequest request,
            Authentication authentication
    ) {
        LabelResponse response = labelService.create(projectId, authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // LABEL-03 라벨 수정
    @PutMapping("/{labelId}")
    public ResponseEntity<LabelResponse> update(
            @PathVariable Long projectId,
            @PathVariable Long labelId,
            @Valid @RequestBody LabelUpdateRequest request,
            Authentication authentication
    ) {
        LabelResponse response = labelService.update(projectId, labelId, authentication.getName(), request);
        return ResponseEntity.ok(response);
    }
}
