package com.buildpc.assembly.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record Machine(@NotNull String name, @NotNull Integer quantity, @NotNull List<MachinePart> parts) {
}
