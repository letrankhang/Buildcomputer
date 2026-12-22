package com.buildpc.builder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TemplateRequest(@NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String name,
        @NotNull Purpose purpose, @NotNull Boolean active) {
}
