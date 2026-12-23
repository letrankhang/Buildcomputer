package com.buildpc.chat.dto;

import jakarta.validation.constraints.NotNull;

public record ChatDetail(@NotNull ChatSummary chat, @NotNull ChatThread thread) {
}
