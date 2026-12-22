package com.buildpc.builder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BundleRequest(@NotBlank @Size(max = 64) @Pattern(regexp = "\\P{Cc}*") String sku) {
}
