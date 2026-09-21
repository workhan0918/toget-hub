package com.togethub.task.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.common.config.SecurityConfig;
import com.togethub.task.dto.response.StatusResponse;
import com.togethub.task.service.StatusService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StatusController.class)
@Import(SecurityConfig.class)
class StatusControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StatusService statusService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @DisplayName("STATUS-001 프로젝트 상태 목록을 조회할 수 있다")
    @WithMockUser(username = "member@test.com")
    void getStatuses() throws Exception {
        Long projectId = 100L;
        List<StatusResponse> response = List.of(
                new StatusResponse(1L, "할 일", "#6B7280", true, 0),
                new StatusResponse(2L, "진행 중", "#3B82F6", true, 1),
                new StatusResponse(3L, "완료", "#22C55E", true, 2)
        );

        when(statusService.getStatuses(projectId, "member@test.com"))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/projects/{projectId}/statuses", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].name").value("할 일"))
                .andExpect(jsonPath("$[0].colorCode").value("#6B7280"))
                .andExpect(jsonPath("$[0].systemDefault").value(true))
                .andExpect(jsonPath("$[0].position").value(0))
                .andExpect(jsonPath("$[2].name").value("완료"));

        verify(statusService).getStatuses(projectId, "member@test.com");
    }

    @Test
    @DisplayName("STATUS-002 인증하지 않으면 프로젝트 상태 목록을 조회할 수 없다")
    void rejectGetStatusesWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/projects/{projectId}/statuses", 100L))
                .andExpect(status().isUnauthorized());
    }
}
