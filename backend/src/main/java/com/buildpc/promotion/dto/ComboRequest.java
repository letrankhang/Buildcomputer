package com.buildpc.promotion.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ComboRequest(@NotNull @Valid Schedule schedule,
        @NotNull @Positive @Max(100_000_000_000L) Long discount,
        @NotEmpty @Size(max = 20) List<@NotNull @Valid Item> items) {

    @Schema(name = "ComboRequestItem")
    public record Item(@NotBlank @Size(max = 64) @Pattern(regexp = "\\P{Cc}*") String sku, @NotNull @Min(1) @Max(99) Integer quantity) {
    }
}
