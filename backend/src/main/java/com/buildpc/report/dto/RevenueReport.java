package com.buildpc.report.dto;

import java.util.List;

import com.buildpc.order.dto.RevenuePoint;
import jakarta.validation.constraints.NotNull;

public record RevenueReport(@NotNull Long revenue, @NotNull Long orders, @NotNull List<RevenuePoint> points) {
}
