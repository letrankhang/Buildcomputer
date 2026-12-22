package com.buildpc.order.dto;

import java.util.List;

import com.buildpc.common.address.Province;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PreviewRequest(@NotNull Province province,
        @NotEmpty @Size(max = 50) List<@NotNull @Valid OrderLineRequest> lines) {
}
