package com.buildpc.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateStaffRequest(@NotNull @EmailAddress String email,
        @NotNull @SingleLine @Size(max = 100) String fullName, @PhoneNumber String phone, @NotBlank String role) {
}
