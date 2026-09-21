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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/labels")
@RequiredArgsConstructor
public class LabelController {

    private final LabelService labelService;

    // LB-01
    @PostMapping
    public ResponseEntity<LabelResponse> create(
            @PathVariable Long projectId,
            @Valid @RequestBody LabelCreateRequest request,
            Authentication authentication
    ) {
        LabelResponse response = labelService.create(projectId, authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // LB-02
    @GetMapping
    public ResponseEntity<List<LabelResponse>> getLabels(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(labelService.getLabels(projectId, authentication.getName()));
    }

    // LB-03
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

    // LB-04
    @DeleteMapping("/{labelId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long projectId,
            @PathVariable Long labelId,
            Authentication authentication
    ) {
        labelService.delete(projectId, labelId, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
