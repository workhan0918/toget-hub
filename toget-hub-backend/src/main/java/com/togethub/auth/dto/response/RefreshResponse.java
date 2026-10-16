package com.togethub.auth.dto.response;

public record RefreshResponse(
        String accessToken,
        String refreshToken
) {
}
