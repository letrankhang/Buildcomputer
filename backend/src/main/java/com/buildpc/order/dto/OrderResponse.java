package com.buildpc.order.dto;

import java.time.Instant;
import java.util.List;

import com.buildpc.assembly.dto.AssemblyStatus;
import com.buildpc.promotion.dto.Discount;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record OrderResponse(@NotNull String code, @NotNull OrderStatus status, @NotNull PaymentMethod paymentMethod,
        @NotNull PaymentStatus paymentStatus, @NotNull Long subtotal, @NotNull List<Discount> discounts,
        @NotNull Long shippingFee,
        @NotNull Long assemblyFee, @NotNull Long total,
        @NotNull ShipTo shipTo, InvoiceInfo invoice, @NotNull String note, @NotNull Instant createdAt,
        @Schema(description = "Only while a bank transfer is awaited") TransferInfo transfer,
        @Schema(description = "Only while an online payment is awaited") Instant payBefore,
        @Schema(description = "Only when the shop puts computers together for it") AssemblyStatus assembly,
        ShipmentInfo shipment, @NotNull Boolean cancelRequested, @NotNull List<OrderLine> lines,
        @NotNull List<OrderStep> history) {
}
