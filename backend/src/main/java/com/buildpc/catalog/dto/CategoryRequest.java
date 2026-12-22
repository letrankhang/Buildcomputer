package com.buildpc.catalog.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CategoryRequest(Long parentId, @NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String name,
        @Size(max = 120) @Pattern(regexp = "(?:[a-z0-9]+(?:-[a-z0-9]+)*)?",
            message = "Đường dẫn chỉ gồm chữ thường không dấu, số và dấu gạch ngang") String slug,
        @NotNull @Min(0) @Max(10_000) Integer position, @NotNull Boolean active) {
}
