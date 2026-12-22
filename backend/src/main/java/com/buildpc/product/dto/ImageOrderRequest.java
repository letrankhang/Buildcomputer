package com.buildpc.product.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ImageOrderRequest(@NotNull @Size(max = 20) List<@NotNull Long> ids) {
}
