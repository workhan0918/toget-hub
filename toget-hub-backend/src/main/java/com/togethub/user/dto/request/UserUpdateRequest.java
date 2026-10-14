package com.togethub.user.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @NotBlank(message = "이름은 필수 입력값입니다.")
        @Size(max = 100, message = "이름은 최대 100자까지만 입력 가능합니다.")
        String name,

        @Size(max = 100, message = "별명은 최대 100자까지만 입력 가능합니다.")
        String nickname,

        @NotBlank(message = "연락처는 필수 입력값입니다.")
        @Pattern(
                regexp = "^\\s*$|^\\d{2,3}-\\d{3,4}-\\d{4}$",
                message = "연락처 형식이 올바르지 않습니다. (예: 010-1234-5678)"
        )
        String phone
) {
}
