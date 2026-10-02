package com.togethub.task.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.comment.dto.response.CommentResponse;
import com.togethub.common.config.SecurityConfig;
import com.togethub.task.dto.request.TaskBulkDeleteRequest;
import com.togethub.task.dto.request.TaskCreateRequest;
import com.togethub.task.dto.request.TaskStatusUpdateRequest;
import com.togethub.task.dto.request.TaskUpdateRequest;
import com.togethub.task.dto.response.TaskDetailResponse;
import com.togethub.task.dto.response.TaskResponse;
import com.togethub.task.service.TaskService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
@Import(SecurityConfig.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @DisplayName("태스크 생성 테스트")
    @WithMockUser
    void createTaskTest() throws Exception {
        // given
        Long projectId = 100L;
        TaskCreateRequest request = new TaskCreateRequest(2L, "테스트 태스크", "테스트 설명", 1L, LocalDate.now());

        TaskResponse response = TaskResponse.builder()
                .id(1L)
                .sequence(1L)
                .projectId(projectId)
                .creatorId(1L)
                .assigneeId(2L)
                .title("테스트 태스크")
                .description("테스트 설명")
                .statusId(1L)
                .dueDate(LocalDate.now())
                .build();

        Mockito.when(taskService.createTask(eq(projectId), anyString(), ArgumentMatchers.any(TaskCreateRequest.class))).thenReturn(response);

        // when & then
        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.title").value("테스트 태스크"))
                .andExpect(jsonPath("$.projectId").value(100L));
    }

    @Test
    @DisplayName("태스크 단건 조회 테스트")
    @WithMockUser
    void getTaskTest() throws Exception {
        // given
        Long projectId = 100L;
        Long taskId = 1L;

        CommentResponse comment = new CommentResponse(
                10L, null, "첫 댓글입니다", 3L, "댓글쓴이", false, LocalDateTime.now(), LocalDateTime.now()
        );

        TaskDetailResponse response = TaskDetailResponse.builder()
                .id(taskId)
                .projectId(projectId)
                .creatorId(1L)
                .assigneeId(2L)
                .title("조회된 태스크")
                .description("설명")
                .statusId(1L)
                .dueDate(LocalDate.now())
                .comments(List.of(comment))
                .build();

        Mockito.when(taskService.getTask(eq(projectId), eq(taskId), anyString())).thenReturn(response);

        // when & then
        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId))
                .andExpect(jsonPath("$.title").value("조회된 태스크"))
                .andExpect(jsonPath("$.comments.length()").value(1))
                .andExpect(jsonPath("$.comments[0].content").value("첫 댓글입니다"));
    }

    @Test
    @DisplayName("프로젝트별 태스크 목록 조회 테스트")
    @WithMockUser
    void getTasksByProjectTest() throws Exception {
        // given
        Long projectId = 100L;

        TaskResponse response1 = TaskResponse.builder()
                .id(1L)
                .sequence(1L)
                .projectId(projectId)
                .creatorId(1L)
                .assigneeId(2L)
                .title("태스크1")
                .description("설명1")
                .statusId(1L)
                .dueDate(LocalDate.now())
                .build();

        TaskResponse response2 = TaskResponse.builder()
                .id(2L)
                .sequence(2L)
                .projectId(projectId)
                .creatorId(1L)
                .assigneeId(2L)
                .title("태스크2")
                .description("설명2")
                .statusId(1L)
                .dueDate(LocalDate.now())
                .build();

        Mockito.when(taskService.getTasksByProject(eq(projectId), isNull(), anyString())).thenReturn(List.of(response1, response2));

        // when & then
        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("태스크1"))
                .andExpect(jsonPath("$[1].title").value("태스크2"));
    }

    @Test
    @DisplayName("태스크 수정 테스트")
    @WithMockUser
    void updateTaskTest() throws Exception {
        // given
        Long projectId = 100L;
        Long taskId = 1L;
        TaskUpdateRequest request = new TaskUpdateRequest("수정된 태스크", "수정된 설명", 3L, 2L, LocalDate.now());

        TaskResponse response = TaskResponse.builder()
                .id(taskId)
                .sequence(1L)
                .projectId(projectId)
                .creatorId(1L)
                .assigneeId(3L)
                .title("수정된 태스크")
                .description("수정된 설명")
                .statusId(2L)
                .dueDate(LocalDate.now())
                .build();

        Mockito.when(taskService.updateTask(eq(projectId), eq(taskId), anyString(), ArgumentMatchers.any(TaskUpdateRequest.class))).thenReturn(response);

        // when & then
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("수정된 태스크"))
                .andExpect(jsonPath("$.statusId").value(2L));
    }

    @Test
    @DisplayName("태스크 삭제 테스트")
    @WithMockUser
    void deleteTaskTest() throws Exception {
        // given
        Long projectId = 100L;
        Long taskId = 1L;
        Mockito.doNothing().when(taskService).deleteTask(eq(projectId), eq(taskId), anyString());

        // when & then
        mockMvc.perform(delete("/api/v1/projects/{projectId}/tasks/{taskId}", projectId, taskId))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("TASKBULK-001 태스크 다중 삭제 성공")
    @WithMockUser(username = "owner@test.com")
    void deleteTasksTest() throws Exception {
        Long projectId = 100L;
        TaskBulkDeleteRequest request = new TaskBulkDeleteRequest(List.of(1L, 2L));

        mockMvc.perform(delete("/api/v1/projects/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());

        Mockito.verify(taskService).deleteTasks(
                eq(projectId),
                eq("owner@test.com"),
                ArgumentMatchers.any(TaskBulkDeleteRequest.class)
        );
    }

    @Test
    @DisplayName("태스크 상태 변경 테스트")
    @WithMockUser
    void changeStatusTest() throws Exception {
        // given
        Long projectId = 100L;
        Long taskId = 1L;
        TaskStatusUpdateRequest request = new TaskStatusUpdateRequest(3L, null, 2);

        TaskResponse response = TaskResponse.builder()
                .id(taskId)
                .sequence(1L)
                .projectId(projectId)
                .creatorId(1L)
                .assigneeId(2L)
                .title("테스트 태스크")
                .description("설명")
                .statusId(3L)
                .dueDate(LocalDate.now())
                .position(2)
                .build();

        Mockito.when(taskService.changeStatus(eq(projectId), eq(taskId), anyString(), any(TaskStatusUpdateRequest.class))).thenReturn(response);

        // when & then
        mockMvc.perform(patch("/api/v1/projects/{projectId}/tasks/{taskId}/status", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusId").value(3L))
                .andExpect(jsonPath("$.position").value(2));
    }

    @Test
    @DisplayName("태스크 상태 변경 PATCH 요청의 CORS preflight를 허용한다")
    void changeStatusCorsPreflightTest() throws Exception {
        mockMvc.perform(options("/api/v1/projects/16/tasks/89/status")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "PATCH")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Methods", org.hamcrest.Matchers.containsString("PATCH")));
    }
}
