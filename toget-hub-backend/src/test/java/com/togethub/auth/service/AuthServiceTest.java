package com.togethub.auth.service;

import com.togethub.auth.dto.request.RefreshRequest;
import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.auth.repository.RefreshTokenRepository;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.exception.CustomException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("A-03 로그아웃하면 사용자의 리프레시 토큰을 폐기한다")
    void logout() {
        // given
        String requesterEmail = "test@email.com";

        // when
        authService.logout(requesterEmail);

        // then
        verify(refreshTokenRepository).deleteByUserEmail(requesterEmail);
    }

    @Test
    @DisplayName("폐기된 리프레시 토큰으로는 액세스 토큰을 재발급할 수 없다")
    void refreshFailsAfterTokenRevocation() {
        // given
        String token = "revoked-refresh-token";
        String email = "test@email.com";
        RefreshRequest request = new RefreshRequest(token);

        when(jwtTokenProvider.validateRefreshToken(token)).thenReturn(true);
        when(jwtTokenProvider.getEmail(token)).thenReturn(email);
        when(refreshTokenRepository.findByUserEmail(email)).thenReturn(Optional.empty());

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> authService.refresh(request)
        );

        // then
        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
        verify(jwtTokenProvider, never()).createAccessToken(email);
    }

    @Test
    @DisplayName("AUTH-014 유효하지 않은 리프레시 토큰은 액세스 토큰을 재발급할 수 없다")
    void refreshFailsForInvalidRefreshToken() {
        // given
        String token = "expired-or-forged-token";
        RefreshRequest request = new RefreshRequest(token);
        when(jwtTokenProvider.validateRefreshToken(token)).thenReturn(false);

        // when
        CustomException exception = assertThrows(
                CustomException.class,
                () -> authService.refresh(request)
        );

        // then
        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
        verify(jwtTokenProvider).validateRefreshToken(token);
        verify(jwtTokenProvider, never()).getEmail(token);
        verify(refreshTokenRepository, never()).findByUserEmail(token);
        verify(jwtTokenProvider, never()).createAccessToken(token);
    }
}
