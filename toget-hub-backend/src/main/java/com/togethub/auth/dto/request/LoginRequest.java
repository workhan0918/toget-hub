package com.togethub.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// git test 2
public record LoginRequest(
        @NotBlank(message = "이메일은 필수 입력값입니다.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Size(max = 255, message = "이메일은 최대 255자까지만 입력 가능합니다.")
        String email,
        @NotBlank(message = "비밀번호는 필수 입력값입니다.")
        @Size(max = 255, message = "비밀번호는 최대 255자까지만 입력 가능합니다.")
        String password
) {
}
