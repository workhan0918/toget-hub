package com.togethub.invite.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InviteCreateRequest(
        @NotBlank(message = "초대할 이메일은 필수 입력값입니다.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Size(max = 255, message = "이메일은 최대 255자까지만 입력 가능합니다.")
        String email
) {
    public InviteCreateRequest {
        if (email != null) {
            email = email.trim();
        }
    }
}
