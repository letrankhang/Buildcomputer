package com.buildpc.warranty.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record WarrantyTicketRequest(@NotNull Long itemId, @NotNull TicketKind kind, ReturnCause cause,
        @NotNull @Min(1) @Max(999) Integer quantity,
        @NotBlank @Size(max = 2000) @Pattern(regexp = "[\\P{Cc}\\n\\r\\t]*") String description) {
}
