package com.buildpc.order.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PlaceOrderRequest(@NotNull Long addressId, @NotNull PaymentMethod paymentMethod,
        @Valid InvoiceInfo invoice, @NotNull @Size(max = 500) @Pattern(regexp = "\\P{Cc}*") String note,
        @NotEmpty @Size(max = 50) List<@NotNull @Valid OrderLineRequest> lines,
        @Schema(description = "The total the customer saw") @NotNull Long expectedTotal) {
}
