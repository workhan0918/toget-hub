package com.togethub.invite.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.common.config.SecurityConfig;
import com.togethub.invite.domain.InviteStatus;
import com.togethub.invite.dto.response.InviteAcceptResponse;
import com.togethub.invite.service.InviteService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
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
}