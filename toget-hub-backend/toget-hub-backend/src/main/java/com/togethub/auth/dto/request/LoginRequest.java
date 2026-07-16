package com.togethub.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

// git test
public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
) {
}
