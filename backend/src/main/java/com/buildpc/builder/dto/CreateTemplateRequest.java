package com.buildpc.builder.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateTemplateRequest(@NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String name,
        @NotNull Purpose purpose, @NotEmpty @Size(max = 20) List<@NotNull @Valid BuildItem> items) {
}
