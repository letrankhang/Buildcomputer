package com.buildpc.order.dto;

import com.buildpc.common.address.Province;
import jakarta.validation.constraints.NotNull;

public record ShipTo(@NotNull String recipient, @NotNull String phone, @NotNull Province province,
        @NotNull String ward, @NotNull String street) {
}
