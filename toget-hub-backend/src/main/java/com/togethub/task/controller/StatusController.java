package com.togethub.task.controller;

import com.togethub.task.dto.response.StatusResponse;
import com.togethub.task.service.StatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/statuses")
@RequiredArgsConstructor
public class StatusController {

    private final StatusService statusService;

    @GetMapping
    public ResponseEntity<List<StatusResponse>> getStatuses(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                statusService.getStatuses(
                        projectId,
                        authentication.getName()
                )
        );
    }
}
