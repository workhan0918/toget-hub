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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectController.class)
@Import(SecurityConfig.class)
class ProjectControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProjectService projectService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @DisplayName("PROJ-002 인증되지 않은 사용자는 프로젝트를 생성할 수 없다")
    void create_unauthenticated() throws Exception {
        ProjectCreateRequest request = new ProjectCreateRequest("프로젝트", "설명");

        mockMvc.perform(post("/api/v1/workspaces/{workspaceId}/projects", 10L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(projectService);
    }

    @Test
    @DisplayName("PROJ-006 인증되지 않은 사용자는 프로젝트 목록을 조회할 수 없다")
    void list_unauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/workspaces/{workspaceId}/projects", 10L))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(projectService);
    }

    @Test
    @DisplayName("PROJD-002 인증되지 않은 사용자는 프로젝트 상세를 조회할 수 없다")
    void detail_unauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/projects/{projectId}", 10L))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(projectService);
    }

    @Test
    @DisplayName("PROJU-003 인증되지 않은 사용자는 프로젝트를 수정할 수 없다")
    void update_unauthenticated() throws Exception {
        ProjectUpdateRequest request = new ProjectUpdateRequest("수정", "설명");

        mockMvc.perform(put("/api/v1/projects/{projectId}", 10L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(projectService);
    }

    @Test
    @DisplayName("인증되지 않은 사용자는 프로젝트를 삭제할 수 없다")
    void delete_unauthenticated() throws Exception {
        mockMvc.perform(delete("/api/v1/projects/{projectId}", 10L))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(projectService);
    }
}
