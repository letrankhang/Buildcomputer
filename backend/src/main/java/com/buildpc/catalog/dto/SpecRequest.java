package com.buildpc.catalog.dto;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SpecRequest(@NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String label,
        @Size(max = 16) @Pattern(regexp = "\\P{Cc}*") String unit,
        @NotNull @Size(max = 200) List<@NotBlank @Size(max = 60) @Pattern(regexp = "\\P{Cc}*") String> options,
        @NotNull Boolean required, @NotNull Boolean filterable, @NotNull @Min(0) @Max(10_000) Integer position) {
}
