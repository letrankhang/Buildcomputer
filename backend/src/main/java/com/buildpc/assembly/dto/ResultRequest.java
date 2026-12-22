package com.buildpc.assembly.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResultRequest(@NotBlank @Size(max = 1000) @Pattern(regexp = "[^\\p{Cc}]*(\\R[^\\p{Cc}]*)*")
        String result) {
}
