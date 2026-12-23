package com.buildpc.inventory.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DocumentRequest(@NotNull DocumentType type, Long supplierId, Long warehouseId,
        @NotNull @Size(max = 500) @Pattern(regexp = "\\P{Cc}*") String reason,
        @NotEmpty @Size(max = 200) List<@NotNull @Valid DocumentLineRequest> lines, Integer version) {
}
