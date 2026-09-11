package com.togethub.user.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.common.config.SecurityConfig;
import com.togethub.user.dto.request.UserUpdateRequest;
import com.togethub.user.dto.response.UserResponse;
import com.togethub.user.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @DisplayName("USER-01 로그인한 유저는 내 정보를 조회할 수 있다")
    @WithMockUser(username = "test@email.com")
    void getMeTest() throws Exception {
        // given
        UserResponse response = new UserResponse(
                1L, "test@email.com", "한태우", "hanhan", "010-1234-5678",
                LocalDateTime.of(2026, 1, 1, 0, 0)
        );
        Mockito.when(userService.getMe("test@email.com")).thenReturn(response);

        // when & then
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("test@email.com"))
                .andExpect(jsonPath("$.name").value("한태우"))
                .andExpect(jsonPath("$.nickname").value("hanhan"))
                .andExpect(jsonPath("$.phone").value("010-1234-5678"));
    }

    @Test
    @DisplayName("인증되지 않은 사용자는 내 정보를 조회할 수 없다")
    void getMeRequiresAuthentication() throws Exception {
        // when & then
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("USER-01 로그인한 유저는 내 정보를 수정할 수 있다")
    @WithMockUser(username = "test@email.com")
    void updateMeTest() throws Exception {
        // given
        UserUpdateRequest request = new UserUpdateRequest("새이름", "새별명", "010-9999-9999");
        UserResponse response = new UserResponse(
                1L, "test@email.com", "새이름", "새별명", "010-9999-9999",
                LocalDateTime.of(2026, 1, 1, 0, 0)
        );
        Mockito.when(userService.updateMe(eq("test@email.com"), any(UserUpdateRequest.class)))
                .thenReturn(response);

        // when & then
        mockMvc.perform(put("/api/v1/users/me")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("새이름"))
                .andExpect(jsonPath("$.nickname").value("새별명"))
                .andExpect(jsonPath("$.phone").value("010-9999-9999"));
    }

    @Test
    @DisplayName("인증되지 않은 사용자는 내 정보를 수정할 수 없다")
    void updateMeRequiresAuthentication() throws Exception {
        // given
        UserUpdateRequest request = new UserUpdateRequest("새이름", "새별명", "010-9999-9999");

        // when & then
        mockMvc.perform(put("/api/v1/users/me")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userService);
    }
}
