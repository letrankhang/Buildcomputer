package com.buildpc.common.web;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record PageResponse<T>(@NotNull List<T> items, @NotNull Integer page, @NotNull Integer size,
        @NotNull Long total) {
}
