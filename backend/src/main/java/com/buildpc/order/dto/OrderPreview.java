package com.buildpc.order.dto;

import java.util.List;

import com.buildpc.promotion.dto.Discount;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record OrderPreview(@NotNull List<OrderLine> lines, @NotNull Long subtotal, @NotNull List<Discount> discounts,
        @Schema(description = "Why the coupon was not used") String couponProblem, @NotNull Long shippingFee,
        @NotNull Long assemblyFee, @NotNull Long total, @NotNull List<PaymentMethod> paymentMethods) {
}
