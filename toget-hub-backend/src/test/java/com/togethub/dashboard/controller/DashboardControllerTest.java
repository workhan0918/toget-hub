package com.togethub.dashboard.controller;

import com.togethub.dashboard.dto.response.DashboardResponse;
import com.togethub.dashboard.service.DashboardService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DashboardController.class)
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DashboardService dashboardService;

    @Test
    @DisplayName("프로젝트 대시보드 통계를 조회한다")
    @WithMockUser(username = "member@example.com")
    void getDashboard() throws Exception {
        Long projectId = 1L;
        Map<String, Long> statusStats = new LinkedHashMap<>();
        statusStats.put("해야할 일", 1L);
        statusStats.put("진행중", 1L);
        statusStats.put("완료", 2L);

        when(dashboardService.getDashboard(projectId, "member@example.com"))
                .thenReturn(new DashboardResponse(4L, 2L, new BigDecimal("50.00"), statusStats));

        mockMvc.perform(get("/api/v1/projects/{projectId}/dashboard", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTasks").value(4))
                .andExpect(jsonPath("$.doneTasks").value(2))
                .andExpect(jsonPath("$.progressRate").value(50.00))
                .andExpect(jsonPath("$.statusStats['해야할 일']").value(1))
                .andExpect(jsonPath("$.statusStats['진행중']").value(1))
                .andExpect(jsonPath("$.statusStats['완료']").value(2));

        verify(dashboardService).getDashboard(projectId, "member@example.com");
    }
}
