package com.togethub.task.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.common.config.SecurityConfig;
import com.togethub.task.dto.request.TaskCreateRequest;
import com.togethub.task.dto.request.TaskStatusUpdateRequest;
import com.togethub.task.dto.request.TaskUpdateRequest;
import com.togethub.task.service.TaskService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
@Import(SecurityConfig.class)
class TaskControllerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("태스크 생성 실패 - title이 공백이다")
    void create_blankTitle() throws Exception {
        TaskCreateRequest request = new TaskCreateRequest(null, "", null, null, null);

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", 1L)
                        .header("X-USER-ID", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.title").value("title은 필수입니다."));

        verifyNoInteractions(taskService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("태스크 생성 실패 - title이 300자를 초과한다")
    void create_titleTooLong() throws Exception {
        TaskCreateRequest request = new TaskCreateRequest(null, "가".repeat(301), null, null, null);

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", 1L)
                        .header("X-USER-ID", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.title").value("title은 300자를 초과할 수 없습니다."));

        verifyNoInteractions(taskService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("태스크 수정 실패 - title이 공백이다")
    void update_blankTitle() throws Exception {
        TaskUpdateRequest request = new TaskUpdateRequest("   ", null, null, null, null);

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", 1L, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.title").value("title은 필수입니다."));

        verifyNoInteractions(taskService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("태스크 수정 실패 - title이 300자를 초과한다")
    void update_titleTooLong() throws Exception {
        TaskUpdateRequest request = new TaskUpdateRequest("가".repeat(301), null, null, null, null);

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", 1L, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.title").value("title은 300자를 초과할 수 없습니다."));

        verifyNoInteractions(taskService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("태스크 상태 변경 실패 - position이 음수다")
    void changeStatus_negativePosition() throws Exception {
        TaskStatusUpdateRequest request = new TaskStatusUpdateRequest(null, -1);

        mockMvc.perform(patch("/api/v1/projects/{projectId}/tasks/{taskId}/status", 1L, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.position").value("position은 0 이상이어야 합니다."));

        verifyNoInteractions(taskService);
    }
}
