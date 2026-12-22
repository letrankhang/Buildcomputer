package com.buildpc.system.dto;

import jakarta.validation.constraints.NotNull;

public record StatusResponse(@NotNull String status) {
}
