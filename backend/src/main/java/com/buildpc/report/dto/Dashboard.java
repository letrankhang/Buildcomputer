package com.buildpc.report.dto;

import java.util.List;

import com.buildpc.order.dto.OrderQueues;
import com.buildpc.order.dto.OrderSummary;
import jakarta.validation.constraints.NotNull;

public record Dashboard(@NotNull Long revenueToday, @NotNull Long revenueThisMonth, @NotNull Long ordersToday,
        @NotNull OrderQueues queues, @NotNull Long lowStock, @NotNull Long failedInvoices, @NotNull Long newContacts,
        @NotNull Long waitingChats,
        @NotNull List<OrderSummary> latestOrders) {
}
