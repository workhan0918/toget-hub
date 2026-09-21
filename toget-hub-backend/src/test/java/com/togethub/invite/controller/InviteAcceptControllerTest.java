package com.togethub.invite.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.common.config.SecurityConfig;
import com.togethub.common.exception.CustomException;
import com.togethub.invite.domain.InviteStatus;
import com.togethub.invite.dto.response.InviteAcceptResponse;
import com.togethub.invite.service.InviteService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InviteAcceptController.class)
@Import(SecurityConfig.class)
class InviteAcceptControllerTest {
    private static final String MEMBER_EMAIL = "member@test.com";
    private static final String TOKEN = "invite-token";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InviteService inviteService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @WithMockUser(username = MEMBER_EMAIL)
    @DisplayName("INV-02 초대를 수락하면 200과 워크스페이스 정보를 반환한다.")
    void acceptInvitation() throws Exception {
        InviteAcceptResponse response = new InviteAcceptResponse(
                1L,
                "취업 준비",
                InviteStatus.ACCEPTED
        );

        when(inviteService.acceptInvitation(TOKEN, MEMBER_EMAIL))
                .thenReturn(response);

        mockMvc.perform(post(
                        "/api/v1/invitations/{token}/accept",
                        TOKEN
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workspaceId").value(1L))
                .andExpect(jsonPath("$.workspaceName").value("취업 준비"))
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        verify(inviteService)
                .acceptInvitation(TOKEN, MEMBER_EMAIL);
    }

    @Test
    @DisplayName("INV-02 인증되지 않은 사용자는 초대를 수락할 수 없다")
    void acceptInvitation_unauthenticated() throws Exception {
        mockMvc.perform(post(
                        "/api/v1/invitations/{token}/accept",
                        TOKEN
                ))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(inviteService);
    }

    @Test
    @WithMockUser(username = MEMBER_EMAIL)
    @DisplayName("INV-009 초대받은 이메일과 다른 사용자는 403을 반환한다")
    void acceptInvitation_forbiddenForDifferentUser() throws Exception {
        when(inviteService.acceptInvitation(TOKEN, MEMBER_EMAIL))
                .thenThrow(new CustomException(
                        HttpStatus.FORBIDDEN,
                        "초대받은 사용자만 수락할 수 있습니다."
                ));

        mockMvc.perform(post("/api/v1/invitations/{token}/accept", TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(username = MEMBER_EMAIL)
    @DisplayName("INV-005·INV-010 만료된 초대는 410을 반환한다")
    void acceptInvitation_expired() throws Exception {
        when(inviteService.acceptInvitation(TOKEN, MEMBER_EMAIL))
                .thenThrow(new CustomException(
                        HttpStatus.GONE,
                        "만료된 초대링크입니다."
                ));

        mockMvc.perform(post("/api/v1/invitations/{token}/accept", TOKEN))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.status").value(410));
    }

    @Test
    @WithMockUser(username = MEMBER_EMAIL)
    @DisplayName("INV-011 이미 처리된 초대는 409를 반환한다")
    void acceptInvitation_alreadyProcessed() throws Exception {
        when(inviteService.acceptInvitation(TOKEN, MEMBER_EMAIL))
                .thenThrow(new CustomException(
                        HttpStatus.CONFLICT,
                        "이미 처리된 초대링크입니다."
                ));

        mockMvc.perform(post("/api/v1/invitations/{token}/accept", TOKEN))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @WithMockUser(username = MEMBER_EMAIL)
    @DisplayName("INV-006·INV-012 존재하지 않는 토큰은 404를 반환한다")
    void acceptInvitation_tokenNotFound() throws Exception {
        when(inviteService.acceptInvitation(TOKEN, MEMBER_EMAIL))
                .thenThrow(new CustomException(
                        HttpStatus.NOT_FOUND,
                        "초대 정보를 찾을 수 없습니다."
                ));

        mockMvc.perform(post("/api/v1/invitations/{token}/accept", TOKEN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
