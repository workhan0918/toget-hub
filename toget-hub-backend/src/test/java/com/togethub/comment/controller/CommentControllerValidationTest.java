package com.togethub.comment.controller;

import com.togethub.comment.dto.request.CommentCreateRequest;
import com.togethub.comment.dto.request.CommentUpdateRequest;
import com.togethub.comment.service.CommentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CommentController.class)
class CommentControllerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CommentService commentService;

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("댓글 작성 실패 - 내용이 공백이다")
    void create_blankContent() throws Exception {
        CommentCreateRequest request = new CommentCreateRequest("   ", null);

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks/{taskId}/comments", 1L, 1L)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.content").value("댓글 내용을 입력해 주세요."));

        verifyNoInteractions(commentService);
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("댓글 작성 실패 - 내용이 누락됐다")
    void create_missingContent() throws Exception {
        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks/{taskId}/comments", 1L, 1L)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.content").value("댓글 내용을 입력해 주세요."));

        verifyNoInteractions(commentService);
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("댓글 수정 실패 - 내용이 공백이다")
    void update_blankContent() throws Exception {
        CommentUpdateRequest request = new CommentUpdateRequest("   ");

        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/comments/{commentId}", 1L, 1L, 1L)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.content").value("댓글 내용을 입력해 주세요."));

        verifyNoInteractions(commentService);
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("댓글 수정 실패 - 내용이 누락됐다")
    void update_missingContent() throws Exception {
        mockMvc.perform(put("/api/v1/projects/{projectId}/tasks/{taskId}/comments/{commentId}", 1L, 1L, 1L)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.content").value("댓글 내용을 입력해 주세요."));

        verifyNoInteractions(commentService);
    }
}
