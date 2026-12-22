package com.buildpc.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ReasonRequest(@NotBlank @Size(max = 500) @Pattern(regexp = "\\P{Cc}*") String reason) {
}
