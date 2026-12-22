package com.buildpc.inventory.dto;

import jakarta.validation.constraints.NotNull;

public record DocumentVersion(@NotNull Integer version) {
}
