package com.buildpc.identity.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record ConfirmRegistrationRequest(@NotNull @Valid RegisterRequest form, @NotNull @OtpCode String code) {

    @Override
    public String toString() {
        return "ConfirmRegistrationRequest[]";
    }
}
