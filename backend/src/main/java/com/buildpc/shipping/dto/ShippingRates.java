package com.buildpc.shipping.dto;

import java.util.List;

import com.buildpc.common.address.Province;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ShippingRates(@NotNull @Size(max = 34) List<@NotNull @Valid Rate> rates) {

    public record Rate(@NotNull Province province, @NotNull @Min(0) @Max(100_000_000) Long fee) {
    }
}
