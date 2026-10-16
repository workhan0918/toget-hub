package com.togethub.auth.jwt;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class JwtTokenProviderTest {

    private static final String TEST_SECRET =
            "test-secret-key-thaht-is-longer-than-32-bytes";

    private final JwtTokenProvider jwtTokenProvider =
            new JwtTokenProvider(
                    TEST_SECRET,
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

    @Test
    @DisplayName("같은 사용자의 Refresh Token도 서로 다른 ID를 가진다")
    void issuesRefreshTokenWithDifferentIds() {
        String first =
                jwtTokenProvider.createRefreshToken("test@email.com");
        String second =
                jwtTokenProvider.createRefreshToken("test@email.com");

        var key = Keys.hmacShaKeyFor(
                TEST_SECRET.getBytes(StandardCharsets.UTF_8)
        );

        var parser = Jwts.parser()
                .verifyWith(key)
                .build();

        String firstId = parser.parseSignedClaims(first)
                .getPayload()
                .getId();

        String secondId = parser.parseSignedClaims(second)
                .getPayload()
                .getId();

        assertNotNull(firstId);
        assertNotNull(secondId);
        assertNotEquals(firstId, secondId);
        assertNotEquals(first, second);
    }
}
