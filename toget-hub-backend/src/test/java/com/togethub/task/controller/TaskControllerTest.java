package com.togethub.task.controller;

import com.togethub.task.dto.request.TaskCreateRequest;
import com.togethub.task.dto.request.TaskUpdateRequest;
import com.togethub.task.dto.response.TaskResponse;
import com.togethub.task.service.TaskService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TaskService taskService;

    @Test
    @DisplayName("태스크 생성 테스트")
    @WithMockUser
    void createTaskTest() throws Exception {
        // given
        TaskCreateRequest request = new TaskCreateRequest(100L, 2L, "테스트 태스크", "테스트 설명", 1L, LocalDateTime.now());

        TaskResponse response = TaskResponse.builder()
                .id(1L)
                .sequence(1L)
                .projectId(100L)
                .creatorId(1L)
                .assigneeId(2L)
                .title("테스트 태스크")
                .description("테스트 설명")
                .statusId(1L)
                .dueDate(LocalDateTime.now())
                .build();

        Mockito.when(taskService.createTask(eq(1L), ArgumentMatchers.any(TaskCreateRequest.class))).thenReturn(response);

        // when & then
        mockMvc.perform(post("/api/v1/tasks")
                        .header("X-USER-ID", 1L)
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
        Long taskId = 1L;

        TaskResponse response = TaskResponse.builder()
                .id(taskId)
                .sequence(1L)
                .projectId(100L)
                .creatorId(1L)
                .assigneeId(2L)
                .title("조회된 태스크")
                .description("설명")
                .statusId(1L)
                .dueDate(LocalDateTime.now())
                .build();

        Mockito.when(taskService.getTask(taskId)).thenReturn(response);

        // when & then
        mockMvc.perform(get("/api/v1/tasks/{taskId}", taskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId))
                .andExpect(jsonPath("$.title").value("조회된 태스크"));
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
                .dueDate(LocalDateTime.now())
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
                .dueDate(LocalDateTime.now())
                .build();

        Mockito.when(taskService.getTasksByProject(projectId)).thenReturn(List.of(response1, response2));

        // when & then
        mockMvc.perform(get("/api/v1/tasks")
                        .param("projectId", String.valueOf(projectId)))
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
        Long taskId = 1L;
        TaskUpdateRequest request = new TaskUpdateRequest("수정된 태스크", "수정된 설명", 3L, 2L, LocalDateTime.now());

        TaskResponse response = TaskResponse.builder()
                .id(taskId)
                .sequence(1L)
                .projectId(100L)
                .creatorId(1L)
                .assigneeId(3L)
                .title("수정된 태스크")
                .description("수정된 설명")
                .statusId(2L)
                .dueDate(LocalDateTime.now())
                .build();

        Mockito.when(taskService.updateTask(eq(taskId), ArgumentMatchers.any(TaskUpdateRequest.class))).thenReturn(response);

        // when & then
        mockMvc.perform(put("/api/v1/tasks/{taskId}", taskId)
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
        Long taskId = 1L;
        Mockito.doNothing().when(taskService).deleteTask(taskId);

        // when & then
        mockMvc.perform(delete("/api/v1/tasks/{taskId}", taskId))
                .andExpect(status().isNoContent());
    }
}