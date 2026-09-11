package com.togethub.dashboard.dto.response;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record DashboardResponse(
        long totalTasks,
        long doneTasks,
        BigDecimal progressRate,
        Map<String, Long> statusStats
) {
    public DashboardResponse {
        statusStats = Collections.unmodifiableMap(new LinkedHashMap<>(statusStats));
    }
}
