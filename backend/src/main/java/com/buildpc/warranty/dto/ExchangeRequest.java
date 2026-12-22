package com.buildpc.warranty.dto;

import com.buildpc.inventory.dto.Serials;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record ExchangeRequest(@NotNull Boolean resellable,
        @Pattern(regexp = Serials.PATTERN, message = Serials.HINT) String newSerial) {
}
