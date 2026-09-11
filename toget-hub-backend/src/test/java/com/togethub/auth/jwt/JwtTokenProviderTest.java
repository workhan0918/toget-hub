package com.togethub.auth.jwt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtTokenProviderTest {

    private final JwtTokenProvider jwtTokenProvider = new JwtTokenProvider(
            "test-secret-key-that-is-longer-than-32-bytes",
            60_000L,
            120_000L
    );

    @Test
    @DisplayName("액세스 토큰과 리프레시 토큰의 타입을 구분한다")
    void validatesTokenType() {
        // given
        String accessToken = jwtTokenProvider.createAccessToken("test@email.com");
        String refreshToken = jwtTokenProvider.createRefreshToken("test@email.com");

        // when & then
        assertTrue(jwtTokenProvider.validateAccessToken(accessToken));
        assertFalse(jwtTokenProvider.validateAccessToken(refreshToken));
        assertTrue(jwtTokenProvider.validateRefreshToken(refreshToken));
        assertFalse(jwtTokenProvider.validateRefreshToken(accessToken));
    }
}
