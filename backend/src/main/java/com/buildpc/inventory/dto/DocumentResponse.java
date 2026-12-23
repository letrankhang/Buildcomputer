package com.buildpc.inventory.dto;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotNull;

public record DocumentResponse(@NotNull Long id, @NotNull String code, @NotNull DocumentType type,
        @NotNull DocumentStatus status, Long supplierId, String supplierName,
        @NotNull Long warehouseId, @NotNull String warehouse, Long toWarehouseId, String toWarehouse, @NotNull String reason,
        @NotNull String createdBy, @NotNull Instant createdAt, String approvedBy, Instant approvedAt,
        @NotNull Integer version, @NotNull List<DocumentLineResponse> lines) {
}
