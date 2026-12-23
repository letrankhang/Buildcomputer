package com.buildpc.inventory.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TransferRequest(@NotNull Long fromWarehouseId, @NotNull Long toWarehouseId,
        @NotNull @Size(max = 500) @Pattern(regexp = "\\P{Cc}*") String reason,
        @NotEmpty @Size(max = 200) List<@NotNull @Valid TransferLine> lines, Integer version) {

    public record TransferLine(@NotNull Long variantId, @NotNull @Min(1) @Max(1_000_000) Integer quantity) {
    }
}
