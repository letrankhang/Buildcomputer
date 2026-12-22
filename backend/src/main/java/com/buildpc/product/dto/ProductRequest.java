package com.buildpc.product.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProductRequest(@NotNull Long categoryId, @NotNull Long brandId,
        @NotBlank @Size(max = 200) @Pattern(regexp = "\\P{Cc}*") String name,
        @Size(max = 200) @Pattern(regexp = "(?:[a-z0-9]+(?:-[a-z0-9]+)*)?",
                message = "Đường dẫn chỉ gồm chữ thường không dấu, số và dấu gạch ngang") String slug,
        @NotNull @Size(max = 20_000) String description, @NotNull @Min(0) @Max(120) Integer warrantyMonths,
        @NotNull @Size(max = 2000) String warrantyPolicy, @NotNull Boolean active, Integer version) {
}
