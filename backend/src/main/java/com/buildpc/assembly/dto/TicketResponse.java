package com.buildpc.assembly.dto;

import java.util.List;

import com.buildpc.inventory.dto.GoodsLine;
import jakarta.validation.constraints.NotNull;

public record TicketResponse(@NotNull TicketSummary summary, @NotNull List<Machine> machines,
        @NotNull List<GoodsLine> goods, @NotNull String result) {
}
