package com.togethub.comment.controller;

import com.togethub.auth.dto.request.SignupRequest;
import com.togethub.auth.service.AuthService;
import com.togethub.comment.domain.Comment;
import com.togethub.comment.dto.request.CommentRequest;
import com.togethub.comment.dto.response.CommentResponse;
import com.togethub.comment.service.CommentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

import static net.bytebuddy.matcher.ElementMatchers.any;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
    @DisplayName("댓글 생성 테스트")
    void comment_create() throws Exception {
        // given
        CommentRequest request = new CommentRequest(1L, "내용", 1L);
        CommentResponse response = new CommentResponse(1L, 1L, 1L, 1L, "내용", false, LocalDateTime.now(), LocalDateTime.now());

        Mockito.when(commentService.createComment(ArgumentMatchers.any(CommentRequest.class), 1L)).thenReturn(response);
        // when & then
        mockMvc.perform(post("/api/v1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("내용"));


    }
}