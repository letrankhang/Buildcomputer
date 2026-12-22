package com.buildpc.identity.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(@NotNull @SingleLine @Size(max = 100) String fullName, @PhoneNumber String phone) {
}
