package com.togethub.dashboard.controller;

import com.togethub.dashboard.dto.response.AssigneeStatResponse;
import com.togethub.dashboard.dto.response.DashboardResponse;
import com.togethub.dashboard.dto.response.DueSoonTaskResponse;
import com.togethub.dashboard.service.DashboardService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
    @DisplayName("DASH-005 대시보드 조회 실패 - 인증 헤더가 없다")
    void getDashboardWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/projects/{projectId}/dashboard", 1L))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(dashboardService);
    }

    @Test
    @DisplayName("DASH-001 프로젝트 멤버가 대시보드 통계를 정상 조회한다")
    @WithMockUser(username = "member@example.com")
    void getDashboardSuccessfully() throws Exception {
        Long projectId = 1L;
        Map<String, Long> statusStats = new LinkedHashMap<>();
        statusStats.put("해야할 일", 1L);
        statusStats.put("진행중", 1L);
        statusStats.put("완료", 2L);

        when(dashboardService.getDashboard(projectId, "member@example.com"))
                .thenReturn(new DashboardResponse(
                        4L,
                        2L,
                        new BigDecimal("50.00"),
                        statusStats,
                        List.of(
                                new AssigneeStatResponse(1L, "주민형", 3L),
                                new AssigneeStatResponse(2L, "한태우", 0L)
                        ),
                        List.of(
                                new DueSoonTaskResponse(
                                        100L,
                                        "대시보드 구현",
                                        LocalDate.of(2026, 9, 12)
                                )
                        )
                ));

        mockMvc.perform(get("/api/v1/projects/{projectId}/dashboard", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTasks").value(4))
                .andExpect(jsonPath("$.doneTasks").value(2))
                .andExpect(jsonPath("$.progressRate").value(50.00))
                .andExpect(jsonPath("$.statusStats['해야할 일']").value(1))
                .andExpect(jsonPath("$.statusStats['진행중']").value(1))
                .andExpect(jsonPath("$.statusStats['완료']").value(2))
                .andExpect(jsonPath("$.assigneeStats[0].assigneeId").value(1))
                .andExpect(jsonPath("$.assigneeStats[0].assigneeName").value("주민형"))
                .andExpect(jsonPath("$.assigneeStats[0].taskCount").value(3))
                .andExpect(jsonPath("$.assigneeStats[1].assigneeId").value(2))
                .andExpect(jsonPath("$.assigneeStats[1].taskCount").value(0))
                .andExpect(jsonPath("$.dueSoonTasks[0].taskId").value(100))
                .andExpect(jsonPath("$.dueSoonTasks[0].title").value("대시보드 구현"))
                .andExpect(jsonPath("$.dueSoonTasks[0].dueDate").value("2026-09-12"));

        verify(dashboardService).getDashboard(projectId, "member@example.com");
    }
}
