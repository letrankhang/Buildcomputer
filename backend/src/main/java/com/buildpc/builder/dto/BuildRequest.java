package com.buildpc.builder.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BuildRequest(@NotNull @Size(max = 20) List<@NotNull @Valid BuildItem> items) {
}
