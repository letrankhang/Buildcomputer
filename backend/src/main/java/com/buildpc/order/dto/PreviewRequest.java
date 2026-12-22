package com.buildpc.order.dto;

import java.util.List;

import com.buildpc.common.address.Province;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PreviewRequest(@NotNull Province province,
        @NotEmpty @Size(max = 50) List<@NotNull @Valid OrderLineRequest> lines,
        @Schema(description = "Computers of the cart to put together") @Size(max = 10) List<@NotNull Long> assemblyIds,
        @Size(min = 1, max = 32) String couponCode) {

    public PreviewRequest {
        assemblyIds = assemblyIds == null ? List.of() : assemblyIds;
    }
}
