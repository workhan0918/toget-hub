package com.togethub.project.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.common.config.SecurityConfig;
import com.togethub.project.dto.request.ProjectCreateRequest;
import com.togethub.project.dto.request.ProjectUpdateRequest;
import com.togethub.project.service.ProjectService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectController.class)
@Import(SecurityConfig.class)
class ProjectControllerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("프로젝트 생성 실패 - 이름이 공백이다")
    void create_blankName() throws Exception {
        ProjectCreateRequest request = new ProjectCreateRequest("", "프로젝트 설명");

        mockMvc.perform(post("/api/v1/workspaces/{workspaceId}/projects", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name")
                        .value("프로젝트 이름은 필수입니다."));

        verifyNoInteractions(projectService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("프로젝트 생성 실패 - 이름이 100자를 초과한다")
    void create_nameTooLong() throws Exception {
        ProjectCreateRequest request =
                new ProjectCreateRequest("가".repeat(101), "프로젝트 설명");

        mockMvc.perform(post("/api/v1/workspaces/{workspaceId}/projects", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name")
                        .value("프로젝트 이름은 100자 이하여야 합니다."));

        verifyNoInteractions(projectService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("프로젝트 수정 실패 - 이름이 공백이다")
    void update_blankName() throws Exception {
        ProjectUpdateRequest request = new ProjectUpdateRequest("   ", "프로젝트 설명");

        mockMvc.perform(put("/api/v1/projects/{projectId}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name")
                        .value("프로젝트 이름은 필수입니다."));

        verifyNoInteractions(projectService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("프로젝트 수정 실패 - 이름이 100자를 초과한다")
    void update_nameTooLong() throws Exception {
        ProjectUpdateRequest request =
                new ProjectUpdateRequest("가".repeat(101), "프로젝트 설명");

        mockMvc.perform(put("/api/v1/projects/{projectId}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name")
                        .value("프로젝트 이름은 100자 이하여야 합니다."));

        verifyNoInteractions(projectService);
    }
}
