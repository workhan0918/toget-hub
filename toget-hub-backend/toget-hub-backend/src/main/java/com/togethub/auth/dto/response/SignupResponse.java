package com.togethub.auth.dto.response;

public record SignupResponse(
        Long userId,
        String email,
        String name,
        String nickname,
        String phone
) {

}
