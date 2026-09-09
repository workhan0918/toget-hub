package com.togethub.dashboard.controller;

import com.togethub.dashboard.dto.response.DashboardResponse;
import com.togethub.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public ResponseEntity<DashboardResponse> getDashboard(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(dashboardService.getDashboard(projectId, authentication.getName()));
    }
}
