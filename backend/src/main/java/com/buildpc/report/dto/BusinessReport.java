package com.buildpc.report.dto;

import java.time.LocalDate;
import java.util.List;

import com.buildpc.order.dto.BuyerCounts;
import com.buildpc.order.dto.RevenuePoint;
import com.buildpc.order.dto.SalesTotals;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record BusinessReport(@NotNull LocalDate from, @NotNull LocalDate to, @NotNull SalesTotals totals,
        @NotNull List<RevenuePoint> months, @NotNull List<ProductSales> bestSellers,
        @NotNull @Schema(description = "In stock without any movement for a long time") List<IdleProduct> idle,
        @NotNull BuyerCounts buyers, @NotNull List<TopCustomer> topCustomers) {

    public long revenue() {
        return totals.goods() - totals.discounts() - totals.refunds();
    }
}
