package com.togethub.workspaces.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.common.config.SecurityConfig;
import com.togethub.workspaces.dto.request.WorkSpaceUpdateRequest;
import com.togethub.workspaces.dto.request.WorkspaceCreateRequest;
import com.togethub.workspaces.dto.response.WorkspaceResponse;
import com.togethub.workspaces.service.WorkspaceService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WorkspaceController.class)
@Import(SecurityConfig.class)
class WorkspaceControllerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WorkspaceService workspaceService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("워크스페이스 생성 실패 - 이름이 공백이다")
    void create_blankName() throws Exception {
        WorkspaceCreateRequest request =
                new WorkspaceCreateRequest("", "워크스페이스 설명");

        mockMvc.perform(post("/api/v1/workspaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name")
                        .value("워크스페이스 이름은 필수입니다."));

        verifyNoInteractions(workspaceService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("워크스페이스 생성 실패 - 이름이 100자를 초과한다")
    void create_nameTooLong() throws Exception {
        WorkspaceCreateRequest request =
                new WorkspaceCreateRequest("가".repeat(101), "워크스페이스 설명");

        mockMvc.perform(post("/api/v1/workspaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name")
                        .value("워크스페이스 이름은 100자 이하여야 합니다."));

        verifyNoInteractions(workspaceService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("WS-003 워크스페이스 이름이 정확히 100자면 생성할 수 있다")
    void create_nameExactly100Characters() throws Exception {
        WorkspaceCreateRequest request =
                new WorkspaceCreateRequest("가".repeat(100), "워크스페이스 설명");
        WorkspaceResponse response = new WorkspaceResponse(
                1L,
                request.name(),
                request.description(),
                10L,
                "소유자",
                null,
                null
        );

        when(workspaceService.create("owner@test.com", request))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/workspaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(request.name()));
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("워크스페이스 수정 실패 - 이름이 공백이다")
    void update_blankName() throws Exception {
        WorkSpaceUpdateRequest request =
                new WorkSpaceUpdateRequest("   ", "워크스페이스 설명");

        mockMvc.perform(put("/api/v1/workspaces/{workspaceId}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name")
                        .value("워크스페이스 이름은 필수입니다."));

        verifyNoInteractions(workspaceService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("워크스페이스 수정 실패 - 이름이 100자를 초과한다")
    void update_nameTooLong() throws Exception {
        WorkSpaceUpdateRequest request =
                new WorkSpaceUpdateRequest("가".repeat(101), "워크스페이스 설명");

        mockMvc.perform(put("/api/v1/workspaces/{workspaceId}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name")
                        .value("워크스페이스 이름은 100자 이하여야 합니다."));

        verifyNoInteractions(workspaceService);
    }
}
