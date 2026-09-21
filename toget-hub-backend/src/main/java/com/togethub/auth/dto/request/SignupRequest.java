package com.togethub.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank(message = "이메일은 필수 입력값입니다.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Size(max = 255, message = "이메일은 최대 255자까지만 입력 가능합니다.")
        String email,
        @NotBlank(message = "비밀번호는 필수 입력값입니다.")
        @Size(
                min = 8,
                max = 255,
                message = "비밀번호는 8자 이상 255자 이하여야 합니다."
        )
        String password,
        @NotBlank
        @Size(max = 100, message = "이름은 최대 100자까지만 입력 가능합니다.")
        String name,
        @Size(max = 100, message = "닉네임은 최대 100자까지만 입력 가능합니다.")
        String nickname,
        @NotBlank(message = " 전화번호는 필수 입력 값입니다.")
        @Pattern(
                regexp = "^\\d{2,3}-\\d{3,4}-\\d{4}$",
                message = "전화번호 형식이 올바르지 않습니다."
        )
        String phone
) {

}
