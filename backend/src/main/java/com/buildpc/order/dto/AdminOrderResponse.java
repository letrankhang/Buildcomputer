package com.buildpc.order.dto;

import java.time.Instant;
import java.util.List;

import com.buildpc.inventory.dto.GoodsLine;
import com.buildpc.payment.dto.PaymentEvent;
import jakarta.validation.constraints.NotNull;

public record AdminOrderResponse(@NotNull OrderResponse order, @NotNull String customerEmail, String cancelReason,
        Handled payment, @NotNull List<PaymentEvent> onlinePayments, @NotNull List<RefundInfo> refunds, @NotNull Boolean goodsReturned, @NotNull List<GoodsLine> goods,
        @NotNull List<StaffStep> history) {

    public record Handled(@NotNull String by, @NotNull Instant at, @NotNull String note) {
    }

    public record RefundInfo(@NotNull Long id, @NotNull Long amount, Handled approval) {
    }

    public record StaffStep(@NotNull OrderStatus status, @NotNull String note, @NotNull Instant changedAt,
            String changedBy) {
    }
}
