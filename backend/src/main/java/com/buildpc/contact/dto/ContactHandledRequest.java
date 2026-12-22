package com.buildpc.contact.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ContactHandledRequest(@NotNull @Size(max = 1000) String note) {
}
