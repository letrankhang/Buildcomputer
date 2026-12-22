package com.buildpc.order.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record OrderPreview(@NotNull List<OrderLine> lines, @NotNull Long subtotal, @NotNull Long shippingFee,
        @NotNull Long assemblyFee, @NotNull Long total, @NotNull List<PaymentMethod> paymentMethods) {
}
