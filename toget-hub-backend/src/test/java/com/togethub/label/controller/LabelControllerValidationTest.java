package com.togethub.label.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.common.config.SecurityConfig;
import com.togethub.label.domain.LabelColor;
import com.togethub.label.dto.request.LabelCreateRequest;
import com.togethub.label.dto.request.LabelUpdateRequest;
import com.togethub.label.dto.response.LabelResponse;
import com.togethub.label.service.LabelService;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LabelController.class)
@Import(SecurityConfig.class)
class LabelControllerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private LabelService labelService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("라벨 생성 실패 - 이름이 공백이다")
    void create_blankName() throws Exception {
        LabelCreateRequest request = new LabelCreateRequest("", LabelColor.RED);

        mockMvc.perform(post("/api/v1/projects/{projectId}/labels", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name")
                        .value("라벨 이름은 필수입니다."));

        verifyNoInteractions(labelService);
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("라벨 생성 실패 - 이름이 50자를 초과한다")
    void create_nameTooLong() throws Exception {
        LabelCreateRequest request = new LabelCreateRequest("가".repeat(51), LabelColor.RED);

        mockMvc.perform(post("/api/v1/projects/{projectId}/labels", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name")
                        .value("라벨 이름은 50자 이하여야 합니다."));

        verifyNoInteractions(labelService);
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("LABEL-006 라벨 생성 성공 - 이름이 정확히 50자다")
    void create_nameExactlyMaxLength() throws Exception {
        LabelCreateRequest request = new LabelCreateRequest("가".repeat(50), LabelColor.RED);

        when(labelService.create(anyLong(), anyString(), any(LabelCreateRequest.class)))
                .thenReturn(new LabelResponse(1L, 1L, request.name(), LabelColor.RED, "#EF4444", LocalDateTime.now()));

        mockMvc.perform(post("/api/v1/projects/{projectId}/labels", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("LABEL-003 라벨 생성 실패 - 인증 헤더가 없다")
    void create_noAuthentication() throws Exception {
        LabelCreateRequest request = new LabelCreateRequest("긴급", LabelColor.RED);

        mockMvc.perform(post("/api/v1/projects/{projectId}/labels", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(labelService);
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("라벨 생성 실패 - 색상이 없다")
    void create_missingColor() throws Exception {
        String requestJson = "{\"name\":\"긴급\"}";

        mockMvc.perform(post("/api/v1/projects/{projectId}/labels", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.color")
                        .value("라벨 색상은 필수입니다."));

        verifyNoInteractions(labelService);
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("라벨 생성 실패 - 정의되지 않은 색상이다")
    void create_invalidColor() throws Exception {
        String requestJson = "{\"name\":\"긴급\",\"color\":\"NEON\"}";

        mockMvc.perform(post("/api/v1/projects/{projectId}/labels", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(labelService);
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("라벨 수정 실패 - 이름이 공백이다")
    void update_blankName() throws Exception {
        LabelUpdateRequest request = new LabelUpdateRequest("", LabelColor.RED);

        mockMvc.perform(put("/api/v1/projects/{projectId}/labels/{labelId}", 1L, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name")
                        .value("라벨 이름은 필수입니다."));

        verifyNoInteractions(labelService);
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("라벨 수정 실패 - 이름이 50자를 초과한다")
    void update_nameTooLong() throws Exception {
        LabelUpdateRequest request = new LabelUpdateRequest("가".repeat(51), LabelColor.RED);

        mockMvc.perform(put("/api/v1/projects/{projectId}/labels/{labelId}", 1L, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name")
                        .value("라벨 이름은 50자 이하여야 합니다."));

        verifyNoInteractions(labelService);
    }

    @Test
    @DisplayName("LABEL-016 라벨 수정 실패 - 인증 헤더가 없다")
    void update_noAuthentication() throws Exception {
        LabelUpdateRequest request = new LabelUpdateRequest("긴급", LabelColor.RED);

        mockMvc.perform(put("/api/v1/projects/{projectId}/labels/{labelId}", 1L, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(labelService);
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("라벨 수정 실패 - 색상이 없다")
    void update_missingColor() throws Exception {
        String requestJson = "{\"name\":\"긴급\"}";

        mockMvc.perform(put("/api/v1/projects/{projectId}/labels/{labelId}", 1L, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.color")
                        .value("라벨 색상은 필수입니다."));

        verifyNoInteractions(labelService);
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("라벨 수정 실패 - 정의되지 않은 색상이다")
    void update_invalidColor() throws Exception {
        String requestJson = "{\"name\":\"긴급\",\"color\":\"NEON\"}";

        mockMvc.perform(put("/api/v1/projects/{projectId}/labels/{labelId}", 1L, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(labelService);
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("LABEL-009 라벨 목록 조회 성공 - 라벨 배열을 반환한다")
    void getLabels_success() throws Exception {
        when(labelService.getLabels(anyLong(), anyString()))
                .thenReturn(List.of(
                        new LabelResponse(1L, 1L, "긴급", LabelColor.RED, "#EF4444", LocalDateTime.now()),
                        new LabelResponse(2L, 1L, "나중에", LabelColor.GRAY, "#6B7280", LocalDateTime.now())
                ));

        mockMvc.perform(get("/api/v1/projects/{projectId}/labels", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("긴급"))
                .andExpect(jsonPath("$[0].color").value("RED"))
                .andExpect(jsonPath("$[1].name").value("나중에"));
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("LABEL-023 라벨 삭제 성공 - 204와 본문 없음")
    void deleteLabel_success() throws Exception {
        mockMvc.perform(delete("/api/v1/projects/{projectId}/labels/{labelId}", 1L, 1L))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(labelService).delete(1L, 1L, "member@test.com");
    }

    @Test
    @DisplayName("LABEL-025 라벨 삭제 실패 - 인증 헤더가 없다")
    void deleteLabel_noAuthentication() throws Exception {
        mockMvc.perform(delete("/api/v1/projects/{projectId}/labels/{labelId}", 1L, 1L))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(labelService);
    }

    @Test
    @DisplayName("LABEL-012 라벨 목록 조회 실패 - 인증 헤더가 없다")
    void getLabels_noAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/projects/{projectId}/labels", 1L))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(labelService);
    }
}
