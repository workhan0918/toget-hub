package com.togethub.auth.dto.response;

// git test
public record LoginResponse(
    String accessToken,
    String refreshToken
) {
}
