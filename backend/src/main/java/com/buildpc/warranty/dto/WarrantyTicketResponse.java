package com.buildpc.warranty.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record WarrantyTicketResponse(@NotNull WarrantyTicketSummary summary, ReturnCause cause,
        @NotNull Integer quantity, @NotNull String description, @NotNull String result, @NotNull WarrantyItem item,
        @NotNull List<WarrantyPhoto> photos) {
}
