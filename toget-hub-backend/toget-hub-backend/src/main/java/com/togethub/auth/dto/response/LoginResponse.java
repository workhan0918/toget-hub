package com.togethub.auth.dto.response;

public record LoginResponse(
    String accessToken,
    String refreshToken
) {
}
