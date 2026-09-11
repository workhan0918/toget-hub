package com.togethub.user.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @NotBlank(message = "이름은 필수 입력값입니다.")
        @Size(max = 100, message = "이름은 최대 100자까지만 입력 가능합니다.")
        String name,

        @Size(max = 100, message = "별명은 최대 100자까지만 입력 가능합니다.")
        String nickname,

        @NotBlank(message = "연락처는 필수 입력값입니다.")
        @Size(max = 20, message = "연락처는 최대 20자까지만 입력 가능합니다.")
        String phone
) {
}
