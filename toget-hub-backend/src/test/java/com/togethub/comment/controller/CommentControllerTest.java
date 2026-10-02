package com.togethub.comment.controller;

import com.togethub.comment.dto.request.CommentCreateRequest;
import com.togethub.comment.dto.request.CommentUpdateRequest;
import com.togethub.comment.dto.response.CommentCreateResponse;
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

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CommentController.class)
class CommentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CommentService commentService;

    @Test
    @DisplayName("인증 사용자가 댓글을 작성하면 201을 반환한다")
    @WithMockUser(username = "member@test.com")
    void createComment() throws Exception {
        CommentCreateRequest request = new CommentCreateRequest("새 댓글", null);
        CommentCreateResponse response = new CommentCreateResponse(
                300L, null, "새 댓글", "댓글 작성자", LocalDateTime.now()
        );

        when(commentService.createComment(eq(100L), eq(200L), any(CommentCreateRequest.class), eq("member@test.com")))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks/{taskId}/comments", 100L, 200L)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(300L))
                .andExpect(jsonPath("$.content").value("새 댓글"))
                .andExpect(jsonPath("$.author").value("댓글 작성자"));
    }

    @Test
    @DisplayName("공백 댓글 작성 요청은 400을 반환한다")
    @WithMockUser(username = "member@test.com")
    void rejectBlankContent() throws Exception {
        CommentCreateRequest request = new CommentCreateRequest("   ", null);

        mockMvc.perform(post("/api/v1/projects/{projectId}/tasks/{taskId}/comments", 100L, 200L)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("[CMT-012] 인증 없이 댓글 목록을 조회하면 401을 반환한다")
    void getCommentsWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/projects/{projectId}/tasks/{taskId}/comments", 100L, 200L))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(commentService);
    }

    @Test
    @DisplayName("[CMT-017] 인증 없이 댓글을 수정하면 401을 반환한다")
    void updateCommentWithoutAuthentication() throws Exception {
        CommentUpdateRequest request = new CommentUpdateRequest("수정할 댓글");

        mockMvc.perform(put(
                        "/api/v1/projects/{projectId}/tasks/{taskId}/comments/{commentId}",
                        100L, 200L, 300L
                )
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(commentService);
    }

    @Test
    @DisplayName("[CMT-019] 인증 없이 댓글을 삭제하면 401을 반환한다")
    void deleteCommentWithoutAuthentication() throws Exception {
        mockMvc.perform(delete(
                        "/api/v1/projects/{projectId}/tasks/{taskId}/comments/{commentId}",
                        100L, 200L, 300L
                ).with(csrf()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(commentService);
    }
}
