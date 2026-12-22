package com.buildpc.builder.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record RuleFinding(@NotNull String rule, @NotNull RuleLevel level, @NotNull List<Slot> slots,
        @NotNull String message) {
}
