package com.togethub.auth.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
public class JwtTokenProvider {

    private final SecretKey key;
    private final long accessTokenValidityMs;
    private final long refreshTokenValidityMs;

    public JwtTokenProvider(
            // application.yml에 써둔 jwt.secret 값을 가져옴
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-token-validity-ms}") long accessTokenValidityMs,
            @Value("${jwt.refresh-token-validity-ms}") long refreshTokenValidityMs) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes()); //문자열로 된 key를 HMAC-SHA 알고리즘용 키로 만듦
        this.accessTokenValidityMs = accessTokenValidityMs;
        this.refreshTokenValidityMs = refreshTokenValidityMs;
    }

    public String createAccessToken(String email) {
        return createToken(email, accessTokenValidityMs, "access");
    }

    public String createRefreshToken(String email) {
        return createToken(email, refreshTokenValidityMs, "refresh");
    }

    // 토큰 생성
    private String createToken(String email, long validityMs, String tokenType) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + validityMs);

        return Jwts.builder()
                .subject(email) // 토큰 주체 설정 사용자 이메일
                .id(UUID.randomUUID().toString()) // 토큰마다 새로 생성한 UUD
                .claim("type", tokenType) // 타입 구분
                .issuedAt(now) // 발급 시각
                .expiration(expiry) // 만료 시각
                .signWith(key) // 비밀키
                .compact(); // 문자열 반환
    }

    public String getEmail(String token) {
        return parseClaims(token).getSubject();
    }

    public boolean validateToken(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean validateAccessToken(String token) {
        return validateTokenType(token, "access");
    }

    public boolean validateRefreshToken(String token) {
        return validateTokenType(token, "refresh");
    }

    private boolean validateTokenType(String token, String expectedType) {
        try {
            String tokenType = parseClaims(token).get("type", String.class);
            return expectedType.equals(tokenType);
        } catch (Exception e) {
            return false;
        }
    }

    // 토큰 검증
    private Claims parseClaims(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public Duration getRemainingValidity(String token) {
        Instant expiresAt = parseClaims(token)
                .getExpiration()
                .toInstant();

        return Duration.between(Instant.now(), expiresAt);
    }
}
