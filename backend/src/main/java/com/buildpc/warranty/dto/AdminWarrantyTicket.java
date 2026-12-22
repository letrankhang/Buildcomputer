package com.buildpc.warranty.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record AdminWarrantyTicket(@NotNull WarrantyTicketResponse ticket, @NotNull String customerEmail,
        @NotNull String phone, @NotNull Boolean goodsBack,
        @Schema(description = "What the customer paid for the goods, unknown for a part of a ready-made computer")
        Long paid, @NotNull List<RepairLog> logs, @NotNull List<WarrantyTicketSummary> earlier) {
}
