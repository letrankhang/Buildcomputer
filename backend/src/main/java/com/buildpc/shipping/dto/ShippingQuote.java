package com.buildpc.shipping.dto;

import com.buildpc.common.address.Province;
import jakarta.validation.constraints.NotNull;

public record ShippingQuote(@NotNull Province province, @NotNull Long fee) {
}
