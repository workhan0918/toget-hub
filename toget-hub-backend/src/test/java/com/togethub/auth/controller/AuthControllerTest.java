package com.togethub.auth.controller;

import com.togethub.auth.dto.request.LoginRequest;
import com.togethub.auth.dto.request.RefreshRequest;
import com.togethub.auth.dto.request.SignupRequest;
import com.togethub.auth.dto.response.LoginResponse;
import com.togethub.auth.dto.response.RefreshResponse;
import com.togethub.auth.dto.response.SignupResponse;
import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.auth.service.AuthService;
import com.togethub.common.config.SecurityConfig;
import com.togethub.common.exception.CustomException;
import com.togethub.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @DisplayName("회원가입 테스트")
    void signupTest() throws Exception {
        // given
        SignupRequest request = new SignupRequest("test@email.com", "password123", "한태우", "hanhan", "010-1234-5678");
        SignupResponse response = new SignupResponse(1L, "test@email.com", "한태우", "hanhan", "010-1234-5678");

        Mockito.when(authService.signup(any(SignupRequest.class))).thenReturn(response);
        // when & then
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("test@email.com"))
                .andExpect(jsonPath("$.name").value("한태우"))
                .andExpect(jsonPath("$.nickname").value("hanhan"))
                .andExpect(jsonPath("$.phone").value("010-1234-5678"));

    }

    @Test
    @DisplayName("회원가입 실패 테스트 - 이메일 중복")
    void signupTest_duplicateEmail() throws Exception {
        //given
        SignupRequest request = new SignupRequest("duplicate@email.com", "password123","한태우", "hanhan", "010-1234-5678");
        Mockito.when(authService.signup(any(SignupRequest.class)))
                .thenThrow(new CustomException(HttpStatus.CONFLICT, "이미 가입된 이메일 입니다."));
        // when & then
        mockMvc.perform(post("/api/v1/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(jsonPath("$.status").exists())
                .andExpect(jsonPath("$.message").value("이미 가입된 이메일 입니다."));
    }

    @Test
    @DisplayName("로그인 테스트")
    void loginTest() throws Exception {
        // given
        LoginRequest request = new LoginRequest("test@email.com", "password123");
        LoginResponse response = new LoginResponse("accessToken", "refreshToken");

        Mockito.when(authService.login(any(LoginRequest.class))).thenReturn(response);

        // when & then
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(jsonPath("$.accessToken").value("accessToken"))
                .andExpect(jsonPath("$.refreshToken").value("refreshToken"));
    }

    @Test
    @DisplayName("로그아웃 테스트")
    @WithMockUser(username = "test@email.com")
    void logoutTest() throws Exception {
        // when & then
        mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isNoContent());

        verify(authService).logout("test@email.com");
    }

    @Test
    @DisplayName("인증되지 않은 사용자는 로그아웃할 수 없다")
    void logoutRequiresAuthentication() throws Exception {
        // when & then
        mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("A-04 리프레시 토큰으로 액세스 토큰을 재발급한다")
    void refreshTest() throws Exception {
        // given
        RefreshRequest request = new RefreshRequest("refresh-token");
        RefreshResponse response = new RefreshResponse("new-access-token");

        Mockito.when(authService.refresh(any(RefreshRequest.class)))
                .thenReturn(response);

        // when & then
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken")
                        .value("new-access-token"));
    }


}
