package com.buildpc.order.dto;

import java.util.List;
import java.util.Map;

import com.buildpc.inventory.dto.Serials;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ShipRequest(
        @Schema(description = "Code of a connected carrier, which then gives the tracking code") @Size(max = 20)
        String provider,
        @Valid @Schema(description = "Only for a carrier that is not connected") TrackingRequest tracking,
        @NotNull @Size(max = 50) Map<@NotNull Long,
                @NotNull @Size(max = 99) List<@NotNull @Pattern(regexp = Serials.PATTERN,
                        message = Serials.HINT) String>> serials) {
}
