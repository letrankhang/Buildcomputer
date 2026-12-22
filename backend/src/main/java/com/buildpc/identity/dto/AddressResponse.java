package com.buildpc.identity.dto;

import com.buildpc.common.address.Province;
import jakarta.validation.constraints.NotNull;

public record AddressResponse(
        @NotNull Long id,
        @NotNull String recipient,
        @NotNull String phone,
        @NotNull Province province,
        @NotNull String ward,
        @NotNull String street,
        @NotNull Boolean isDefault) {
}
