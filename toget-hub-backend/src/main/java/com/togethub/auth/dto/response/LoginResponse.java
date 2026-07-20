package com.togethub.auth.dto.response;

// git test2
public record LoginResponse(
    String accessToken,
    String refreshToken
) {
}
