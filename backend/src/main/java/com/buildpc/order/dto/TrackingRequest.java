package com.buildpc.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TrackingRequest(
        @NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String carrier,
        @NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String trackingCode) {
}
