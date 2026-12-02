package com.laith.docutrace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AlertRequest(
        @NotBlank
        @Size(max = 100)
        String service,
        @NotBlank
        @Size(max = 100)
        String check,
        @NotBlank
        @Size(max = 500)
        String symptom,
        @Size(max = 100)
        String source
) {
}
