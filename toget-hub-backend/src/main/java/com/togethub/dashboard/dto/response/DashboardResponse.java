package com.togethub.dashboard.dto.response;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record DashboardResponse(
        long totalTasks,
        long doneTasks,
        BigDecimal progressRate,
        Map<String, Long> statusStats,
        List<AssigneeStatResponse> assigneeStats,
        List<DueSoonTaskResponse> dueSoonTasks
) {
    public DashboardResponse {
        statusStats = Collections.unmodifiableMap(new LinkedHashMap<>(statusStats));
        assigneeStats = List.copyOf(assigneeStats);
        dueSoonTasks = List.copyOf(dueSoonTasks);
    }
}
