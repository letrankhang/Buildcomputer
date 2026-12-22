package com.buildpc.identity.dto;

import com.buildpc.common.address.Province;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @NotNull @SingleLine @Size(max = 100) String recipient,
        @NotNull @PhoneNumber String phone,
        @NotNull Province province,
        @NotNull @SingleLine @Size(max = 100) String ward,
        @NotNull @SingleLine @Size(max = 200) String street,
        @NotNull Boolean makeDefault) {
}
