package com.buildpc.order.dto;

import java.util.List;
import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ShipRequest(
        @NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String carrier,
        @NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String trackingCode,
        @NotNull @Size(max = 50) Map<@NotNull Long,
                @NotNull @Size(max = 99) List<@NotNull @Pattern(regexp = ShipRequest.SERIAL,
                        message = "Serial chỉ gồm chữ không dấu, số và các dấu . _ / -") String>> serials) {

    static final String SERIAL = "[A-Za-z0-9][A-Za-z0-9._/-]{0,63}";
}
