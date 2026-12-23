package com.buildpc.order.dto;

import java.time.Instant;
import java.util.List;

import com.buildpc.shipping.dto.ParcelStep;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ShipmentInfo(@NotNull String carrier,
        @Schema(description = "Missing until the carrier has answered") String trackingCode,
        @NotNull Instant shippedAt, @NotNull List<ParcelStep> journey) {
}
