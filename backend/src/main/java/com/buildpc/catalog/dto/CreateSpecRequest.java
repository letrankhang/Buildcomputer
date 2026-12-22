package com.buildpc.catalog.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CreateSpecRequest(@NotNull Long categoryId,
        @NotNull @Pattern(regexp = "[a-z][a-z0-9_]{0,39}",
                message = "Mã bắt đầu bằng chữ thường, chỉ gồm chữ thường, số và dấu gạch dưới") String code,
        @NotNull SpecKind type, @NotNull @Valid SpecRequest details) {
}
