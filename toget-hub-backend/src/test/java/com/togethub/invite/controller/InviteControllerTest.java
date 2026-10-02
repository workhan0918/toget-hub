package com.togethub.invite.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.common.config.SecurityConfig;
import com.togethub.invite.dto.request.InviteCreateRequest;
import com.togethub.invite.dto.response.InviteCreateResponse;
import com.togethub.invite.service.InviteService;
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

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InviteController.class)
@Import(SecurityConfig.class)
class InviteControllerTest {

    private static final String OWNER_EMAIL = "owner@test.com";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private InviteService inviteService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @WithMockUser(username = OWNER_EMAIL)
    @DisplayName("INV-01 초대를 생성하면 201과 초대 정보를 반환한다")
    void createInvitation() throws Exception {
        Long workspaceId = 1L;
        InviteCreateRequest request = new InviteCreateRequest("member@test.com");
        InviteCreateResponse response = new InviteCreateResponse(
                "http://localhost:5173/invitations/token-value",
                "token-value",
                LocalDateTime.of(2026, 9, 16, 12, 0)
        );

        when(inviteService.createInvitation(workspaceId, OWNER_EMAIL, request)).thenReturn(response);

        mockMvc.perform(post("/api/v1/workspaces/{workspaceId}/invitations", workspaceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.inviteUrl").value(response.inviteUrl()))
                .andExpect(jsonPath("$.token").value(response.token()))
                .andExpect(jsonPath("$.expiresAt").value("2026-09-16T12:00:00"));

        verify(inviteService).createInvitation(workspaceId, OWNER_EMAIL, request);
    }

    @Test
    @WithMockUser(username = OWNER_EMAIL)
    @DisplayName("INV-01 초대 이메일 형식이 잘못되면 400을 반환한다")
    void createInvitation_invalidEmail() throws Exception {
        mockMvc.perform(post("/api/v1/workspaces/{workspaceId}/invitations", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"invalid-email"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").value("올바른 이메일 형식이 아닙니다."));

        verifyNoInteractions(inviteService);
    }

    @Test
    @DisplayName("인증되지 않은 사용자는 초대 API를 호출할 수 없다")
    void createInvitation_unauthenticated() throws Exception {
        mockMvc.perform(post("/api/v1/workspaces/{workspaceId}/invitations", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"member@test.com"}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(inviteService);
    }
}
