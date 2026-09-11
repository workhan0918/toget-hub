package com.togethub.user.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.exception.CustomException;
import com.togethub.user.dto.request.UserUpdateRequest;
import com.togethub.user.dto.response.UserResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("USER-01 로그인한 유저는 자신의 정보를 조회할 수 있다")
    void getMe() {
        // given
        User user = mock(User.class);
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 0, 0);
        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("test@email.com");
        when(user.getName()).thenReturn("한태우");
        when(user.getNickname()).thenReturn("hanhan");
        when(user.getPhone()).thenReturn("010-1234-5678");
        when(user.getCreatedAt()).thenReturn(createdAt);
        when(userRepository.findByEmail("test@email.com")).thenReturn(Optional.of(user));

        // when
        UserResponse response = userService.getMe("test@email.com");

        // then
        assertEquals(1L, response.id());
        assertEquals("test@email.com", response.email());
        assertEquals("한태우", response.name());
        assertEquals("hanhan", response.nickname());
        assertEquals("010-1234-5678", response.phone());
        assertEquals(createdAt, response.createdAt());
    }

    @Test
    @DisplayName("존재하지 않는 유저는 조회할 수 없다")
    void getMeNotFound() {
        // given
        when(userRepository.findByEmail("unknown@email.com")).thenReturn(Optional.empty());

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> userService.getMe("unknown@email.com")
        );

        // then
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    @DisplayName("USER-01 로그인한 유저는 자신의 이름, 별명, 연락처를 수정할 수 있다")
    void updateMe() {
        // given
        User user = mock(User.class);
        UserUpdateRequest request = new UserUpdateRequest("새이름", "새별명", "010-9999-9999");

        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("test@email.com");
        when(user.getName()).thenReturn("새이름");
        when(user.getNickname()).thenReturn("새별명");
        when(user.getPhone()).thenReturn("010-9999-9999");
        when(userRepository.findByEmail("test@email.com")).thenReturn(Optional.of(user));

        // when
        UserResponse response = userService.updateMe("test@email.com", request);

        // then
        verify(user).update("새이름", "새별명", "010-9999-9999");
        assertEquals("새이름", response.name());
        assertEquals("새별명", response.nickname());
        assertEquals("010-9999-9999", response.phone());
    }

    @Test
    @DisplayName("존재하지 않는 유저는 정보를 수정할 수 없다")
    void updateMeNotFound() {
        // given
        UserUpdateRequest request = new UserUpdateRequest("새이름", "새별명", "010-9999-9999");
        when(userRepository.findByEmail("unknown@email.com")).thenReturn(Optional.empty());

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> userService.updateMe("unknown@email.com", request)
        );

        // then
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }
}
