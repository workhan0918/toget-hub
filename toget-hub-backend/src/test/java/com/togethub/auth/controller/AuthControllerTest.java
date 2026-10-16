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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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
import org.springframework.test.context.TestPropertySource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "app.frontend-url=https://frontend.example.com")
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
        SignupRequest request = new SignupRequest("duplicate@email.com", "password123", "한태우", "hanhan", "010-1234-5678");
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
        RefreshResponse response = new RefreshResponse(
                "new-access-token",
                "new-refresh-token"
                );

        Mockito.when(authService.refresh(any(RefreshRequest.class)))
                .thenReturn(response);

        // when & then
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken")
                        .value("new-access-token"))
                .andExpect(jsonPath("$.refreshToken")
                        .value("new-refresh-token"));
    }

    @Test
    @DisplayName("회원가입 실패 - 필수 입력값이 공백이다")
    void signup_blankRequiredFields() throws Exception {
        // given
        SignupRequest request = new SignupRequest(
                "",
                "",
                "",
                "nickname",
                ""
        );

        // when & then
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("요청 값이 올바르지 않습니다."))
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.phone").exists());

        verifyNoInteractions(authService);
    }


    @Test
    @DisplayName("회원가입 실패 - 이메일 형식이 올바르지 않다")
    void signup_invalidEmail() throws Exception {
        // given
        SignupRequest request = new SignupRequest(
                "invalid-email",
                "password123",
                "한태우",
                "hanhan",
                "010-1234-5678"
        );

        // when & then
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email")
                        .value("올바른 이메일 형식이 아닙니다."));

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("회원가입 실패 - 비밀번호가 8자 미만이다")
    void signup_passwordTooShort() throws Exception {
        // given
        SignupRequest request = new SignupRequest(
                "test@email.com",
                "1234567",
                "한태우",
                "hanhan",
                "010-1234-5678"
        );

        // when & then
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password")
                        .value("비밀번호는 8자 이상 255자 이하여야 합니다."));

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("AUTH-015 회원가입 성공 - 비밀번호가 정확히 8자다")
    void signup_passwordExactlyMinimumLength() throws Exception {
        // given
        SignupRequest request = new SignupRequest(
                "test@email.com",
                "12345678",
                "한태우",
                "hanhan",
                "010-1234-5678"
        );
        SignupResponse response = new SignupResponse(
                1L,
                request.email(),
                request.name(),
                request.nickname(),
                request.phone()
        );

        Mockito.when(authService.signup(any(SignupRequest.class)))
                .thenReturn(response);

        // when & then
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(request.email()));

        verify(authService).signup(any(SignupRequest.class));
    }

    @Test
    @DisplayName("AUTH-006 회원가입 성공 - 이메일이 정확히 255자다")
    void signup_emailExactlyMaximumLength() throws Exception {
        // given
        String email = "a".repeat(64)
                + "@"
                + "b".repeat(63)
                + "."
                + "c".repeat(63)
                + "."
                + "d".repeat(58)
                + ".com";
        assert email.length() == 255;

        SignupRequest request = new SignupRequest(
                email,
                "password123",
                "한태우",
                "hanhan",
                "010-1234-5678"
        );
        Mockito.when(authService.signup(any(SignupRequest.class)))
                .thenReturn(new SignupResponse(
                        1L,
                        request.email(),
                        request.name(),
                        request.nickname(),
                        request.phone()
                ));

        // when & then
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    @DisplayName("AUTH-006 회원가입 실패 - 이메일이 256자다")
    void signup_emailOverMaximumLength() throws Exception {
        // given
        String email = "a".repeat(64)
                + "@"
                + "b".repeat(63)
                + "."
                + "c".repeat(63)
                + "."
                + "d".repeat(58)
                + ".comx";
        assert email.length() == 256;

        SignupRequest request = new SignupRequest(
                email,
                "password123",
                "한태우",
                "hanhan",
                "010-1234-5678"
        );

        // when & then
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email")
                        .value("이메일은 최대 255자까지만 입력 가능합니다."));

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("AUTH-016 회원가입 실패 - 연락처가 누락됐다")
    void signup_phoneMissing() throws Exception {
        // given
        SignupRequest request = new SignupRequest(
                "test@email.com",
                "password123",
                "한태우",
                "hanhan",
                null
        );

        // when & then
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.phone")
                        .value(" 전화번호는 필수 입력 값입니다."));

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("회원가입 실패 - 입력값이 최대 길이를 초과한다")
    void signup_fieldsTooLong() throws Exception {
        // given
        String longEmail = "a".repeat(250) + "@test.com";

        SignupRequest request = new SignupRequest(
                longEmail,
                "password123",
                "가".repeat(101),
                "나".repeat(101),
                "1".repeat(21)
        );

        // when & then
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.name")
                        .value("이름은 최대 100자까지만 입력 가능합니다."))
                .andExpect(jsonPath("$.errors.nickname")
                        .value("닉네임은 최대 100자까지만 입력 가능합니다."))
                .andExpect(jsonPath("$.errors.phone").exists());

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("로그인 실패 - 이메일 형식과 비밀번호가 올바르지 않다")
    void login_invalidRequest() throws Exception {
        // given
        LoginRequest request = new LoginRequest(
                "invalid-email",
                ""
        );

        // when & then
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email")
                        .value("올바른 이메일 형식이 아닙니다."))
                .andExpect(jsonPath("$.errors.password")
                        .value("비밀번호는 필수 입력값입니다."));

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("토큰 재발급 실패 - 리프레시 토큰이 비어 있다")
    void refresh_blankRefreshToken() throws Exception {
        // given
        RefreshRequest request = new RefreshRequest("");

        // when & then
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.refreshToken")
                        .value("리프레시 토큰은 필수입니다."));

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("AUTH-014 토큰 재발급 실패 - 만료·위조된 리프레시 토큰")
    void refresh_invalidRefreshToken() throws Exception {
        // given
        RefreshRequest request = new RefreshRequest("expired-or-forged-token");
        Mockito.when(authService.refresh(any(RefreshRequest.class)))
                .thenThrow(new CustomException(
                        HttpStatus.UNAUTHORIZED,
                        "리프레시 토큰이 유효하지 않습니다."
                ));

        // when & then
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message")
                        .value("리프레시 토큰이 유효하지 않습니다."));

        verify(authService).refresh(any(RefreshRequest.class));
    }

    @Test
    @DisplayName("설정된 프론트 주소의 CORS 사전 요청을 허용한다")
    void cors_allowsConfiguredOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "https://frontend.example.com")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers",
                                "content-type, authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "Access-Control-Allow-Origin",
                        "https://frontend.example.com"))
                .andExpect(header().string(
                        "Access-Control-Allow-Credentials", "true"));

        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("허용되지 않은 주소의 CORS 사전 요청을 차단한다.")
    void cors_rejectsUnconfiguredOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "https://untrusted.example.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(
                        "Access-Control-Allow-Origin"));

        verifyNoInteractions(authService);
    }
}
