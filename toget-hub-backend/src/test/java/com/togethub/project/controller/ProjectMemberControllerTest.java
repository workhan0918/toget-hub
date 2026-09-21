package com.togethub.project.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.common.config.SecurityConfig;
import com.togethub.project.dto.request.ProjectMemberAddRequest;
import com.togethub.project.dto.response.ProjectMemberResponse;
import com.togethub.project.service.ProjectMemberService;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectMemberController.class)
@Import(SecurityConfig.class)
class ProjectMemberControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProjectMemberService projectMemberService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("PM-001 프로젝트 멤버 추가 요청을 서비스에 전달하고 201을 반환한다")
    void addMember() throws Exception {
        ProjectMemberAddRequest request = new ProjectMemberAddRequest(3L);
        ProjectMemberResponse response = new ProjectMemberResponse(
                3L, "멤버", "MEMBER", LocalDateTime.now());
        when(projectMemberService.addMember(10L, "owner@test.com", request)).thenReturn(response);

        mockMvc.perform(post("/api/v1/projects/{projectId}/members", 10L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(3))
                .andExpect(jsonPath("$.name").value("멤버"))
                .andExpect(jsonPath("$.role").value("MEMBER"));

        verify(projectMemberService).addMember(10L, "owner@test.com", request);
    }

    @Test
    @WithMockUser(username = "member@test.com")
    @DisplayName("PM-007 프로젝트 멤버 목록 조회 요청을 서비스에 전달하고 200을 반환한다")
    void getMembers() throws Exception {
        ProjectMemberResponse response = new ProjectMemberResponse(
                3L, "멤버", "MEMBER", LocalDateTime.now());
        when(projectMemberService.getMembers(10L, "member@test.com"))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/projects/{projectId}/members", 10L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(3))
                .andExpect(jsonPath("$[0].name").value("멤버"))
                .andExpect(jsonPath("$[0].role").value("MEMBER"));

        verify(projectMemberService).getMembers(10L, "member@test.com");
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("PM-006 프로젝트 멤버 추가 요청에서 userId가 누락되면 400을 반환한다")
    void addMemberWithoutUserId() throws Exception {
        mockMvc.perform(post("/api/v1/projects/{projectId}/members", 10L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.userId")
                        .value("추가할 사용자 ID는 필수입니다."));

        verifyNoInteractions(projectMemberService);
    }

    @Test
    @WithMockUser(username = "owner@test.com")
    @DisplayName("PM-009 프로젝트 멤버 제거 요청을 서비스에 전달하고 204를 반환한다")
    void removeMember() throws Exception {
        mockMvc.perform(delete("/api/v1/projects/{projectId}/members/{userId}", 10L, 3L))
                .andExpect(status().isNoContent());

        verify(projectMemberService).removeMember(10L, "owner@test.com", 3L);
    }

    @Test
    @DisplayName("PM-002 인증되지 않은 사용자는 프로젝트 멤버를 추가할 수 없다")
    void addMember_unauthenticated() throws Exception {
        ProjectMemberAddRequest request = new ProjectMemberAddRequest(3L);

        mockMvc.perform(post("/api/v1/projects/{projectId}/members", 10L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(projectMemberService);
    }

    @Test
    @DisplayName("인증되지 않은 사용자는 프로젝트 멤버를 삭제할 수 없다")
    void removeMember_unauthenticated() throws Exception {
        mockMvc.perform(delete("/api/v1/projects/{projectId}/members/{userId}", 10L, 3L))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(projectMemberService);
    }
}
