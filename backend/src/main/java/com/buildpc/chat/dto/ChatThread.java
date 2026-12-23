package com.buildpc.chat.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record ChatThread(@NotNull List<ChatMessage> messages, @NotNull Boolean hasOlder, @NotNull Integer unread) {
}
