package com.buildpc.warranty.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record WarrantyNote(@NotBlank @Size(max = 1000) @Pattern(regexp = "[\\P{Cc}\\n\\r\\t]*") String note) {
}
