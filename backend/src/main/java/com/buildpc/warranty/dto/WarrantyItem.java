package com.buildpc.warranty.dto;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record WarrantyItem(@NotNull Long id, @NotNull String orderCode, @NotNull String name, String serial,
        @NotNull Integer quantity, @NotNull LocalDate soldOn, LocalDate warrantyUntil, @NotNull LocalDate returnUntil,
        @NotNull @Schema(description = "False once the goods were given back or replaced") Boolean active,
        @NotNull Boolean underWarranty, @NotNull Boolean returnable, Long openTicket) {
}
