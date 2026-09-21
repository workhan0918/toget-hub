package com.togethub.task.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.common.config.SecurityConfig;
import com.togethub.task.dto.request.TaskCreateRequest;
import com.togethub.task.dto.request.TaskStatusUpdateRequest;
import com.togethub.task.dto.request.TaskUpdateRequest;
import com.togethub.task.dto.response.TaskResponse;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
    @DisplayName("TASK-005 태스크 생성 성공 - title이 정확히 300자다")
    void create_titleExactlyMaxLength() throws Exception {
        TaskCreateRequest request = new TaskCreateRequest(null, "가".repeat(300), null, null, null);

        TaskResponse response = TaskResponse.builder()
                .id(1L)
                .projectId(1L)
                .creatorId(1L)
                .title(request.title())
                .statusId(1L)
                .build();

        when(taskService.createTask(anyLong(), anyString(), any(TaskCreateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", 1L)
                        .header("X-USER-ID", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("TASK-002 태스크 생성 실패 - 인증 헤더가 없다")
    void create_noAuthentication() throws Exception {
        TaskCreateRequest request = new TaskCreateRequest(null, "제목", null, null, null);

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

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
    @DisplayName("TASKU-003 태스크 수정 실패 - 인증 헤더가 없다")
    void update_noAuthentication() throws Exception {
        TaskUpdateRequest request = new TaskUpdateRequest("제목", null, null, null, null);

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", 1L, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(taskService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("TASKL-002 태스크 목록 조회 - status=TODO 별칭으로 필터링할 수 있다")
    void getTasks_statusAliasFilter() throws Exception {
        when(taskService.getTasksByProject(anyLong(), eq("TODO"), anyString())).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks", 1L)
                        .param("status", "TODO"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TASKL-005 태스크 목록 조회 실패 - 인증 헤더가 없다")
    void getTasks_noAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks", 1L))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(taskService);
    }

    @Test
    @DisplayName("TASKD-002 태스크 상세 조회 실패 - 인증 헤더가 없다")
    void getTask_noAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", 1L, 1L))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(taskService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("태스크 상태 변경 실패 - position이 음수다")
    void changeStatus_negativePosition() throws Exception {
        TaskStatusUpdateRequest request = new TaskStatusUpdateRequest(null, null, -1);

        mockMvc.perform(patch("/api/v1/projects/{projectId}/tasks/{taskId}/status", 1L, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.position").value("position은 0 이상이어야 합니다."));

        verifyNoInteractions(taskService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("TASKS-002 태스크 상태 변경 실패 - statusId에 잘못된 값을 보낸다")
    void changeStatus_invalidStatusValue() throws Exception {
        String requestJson = "{\"statusId\":\"INVALID\"}";

        mockMvc.perform(patch("/api/v1/projects/{projectId}/tasks/{taskId}/status", 1L, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(taskService);
    }

    @Test
    @DisplayName("TASKS-004 태스크 상태 변경 실패 - 인증 헤더가 없다")
    void changeStatus_noAuthentication() throws Exception {
        TaskStatusUpdateRequest request = new TaskStatusUpdateRequest(2L, null, 0);

        mockMvc.perform(patch("/api/v1/projects/{projectId}/tasks/{taskId}/status", 1L, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(taskService);
    }

    @Test
    @DisplayName("TASKDEL-001 태스크 삭제 실패 - 인증 헤더가 없다")
    void delete_noAuthentication() throws Exception {
        mockMvc.perform(delete("/api/v1/projects/{projectId}/tasks/{taskId}", 1L, 1L))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(taskService);
    }
}
