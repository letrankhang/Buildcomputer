package com.buildpc.assembly.dto;

import com.buildpc.inventory.dto.Serials;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ReplaceRequest(@NotNull Long variantId,
        @Pattern(regexp = Serials.PATTERN, message = Serials.HINT) String faultySerial,
        @Pattern(regexp = Serials.PATTERN, message = Serials.HINT) String newSerial,
        @NotBlank @Size(max = 300) @Pattern(regexp = "\\P{Cc}*") String reason) {
}
