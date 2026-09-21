package com.togethub.label.dto.request;

import com.togethub.label.domain.LabelColor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LabelCreateRequest(
        @NotBlank(message = "라벨 이름은 필수입니다.")
        @Size(max = 50, message = "라벨 이름은 50자 이하여야 합니다.")
        String name,

        @NotNull(message = "라벨 색상은 필수입니다.")
        LabelColor color
) {
}
