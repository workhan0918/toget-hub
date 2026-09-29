package com.togethub.user.controller;

import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.common.config.SecurityConfig;
import com.togethub.user.dto.request.UserUpdateRequest;
import com.togethub.user.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @Test
    @WithMockUser(username = "test@email.com")
    @DisplayName("내 정보 수정 실패 - 이름이 공백이다")
    void update_blankName() throws Exception {
        UserUpdateRequest request = new UserUpdateRequest("   ", "별명", "010-1234-5678");

        mockMvc.perform(put("/api/v1/users/me")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name").value("이름은 필수 입력값입니다."));

        verifyNoInteractions(userService);
    }

    @Test
    @WithMockUser(username = "test@email.com")
    @DisplayName("내 정보 수정 실패 - 이름이 100자를 초과한다")
    void update_nameTooLong() throws Exception {
        UserUpdateRequest request = new UserUpdateRequest("가".repeat(101), "별명", "010-1234-5678");

        mockMvc.perform(put("/api/v1/users/me")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name").value("이름은 최대 100자까지만 입력 가능합니다."));

        verifyNoInteractions(userService);
    }

    @Test
    @WithMockUser(username = "test@email.com")
    @DisplayName("내 정보 수정 실패 - 별명이 100자를 초과한다")
    void update_nicknameTooLong() throws Exception {
        UserUpdateRequest request = new UserUpdateRequest("이름", "가".repeat(101), "010-1234-5678");

        mockMvc.perform(put("/api/v1/users/me")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.nickname").value("별명은 최대 100자까지만 입력 가능합니다."));

        verifyNoInteractions(userService);
    }

    @Test
    @WithMockUser(username = "test@email.com")
    @DisplayName("내 정보 수정 실패 - 연락처가 공백이다")
    void update_blankPhone() throws Exception {
        UserUpdateRequest request = new UserUpdateRequest("이름", "별명", "   ");

        mockMvc.perform(put("/api/v1/users/me")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.phone").value("연락처는 필수 입력값입니다."));

        verifyNoInteractions(userService);
    }

    @ParameterizedTest
    @WithMockUser(username = "test@email.com")
    @ValueSource(strings = {"010-1234-567899!!!", "01012345678", "010-12-5678", "010-1234-567", "abc-defg-hijk", "000000000000000000000"})
    @DisplayName("내 정보 수정 실패 - 연락처 형식이 올바르지 않다")
    void update_invalidPhoneFormat(String phone) throws Exception {
        UserUpdateRequest request = new UserUpdateRequest("이름", "별명", phone);

        mockMvc.perform(put("/api/v1/users/me")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.phone").value("연락처 형식이 올바르지 않습니다. (예: 010-1234-5678)"));

        verifyNoInteractions(userService);
    }
}
