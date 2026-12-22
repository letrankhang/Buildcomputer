package com.buildpc.order.dto;

import java.util.List;
import java.util.Map;

import com.buildpc.inventory.dto.Serials;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ShipRequest(
        @NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String carrier,
        @NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String trackingCode,
        @NotNull @Size(max = 50) Map<@NotNull Long,
                @NotNull @Size(max = 99) List<@NotNull @Pattern(regexp = Serials.PATTERN,
                        message = Serials.HINT) String>> serials) {
}
