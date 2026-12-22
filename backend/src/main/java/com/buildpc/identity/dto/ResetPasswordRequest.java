package com.buildpc.identity.dto;

import jakarta.validation.constraints.NotNull;

public record ResetPasswordRequest(
        @NotNull @EmailAddress String email,
        @NotNull @OtpCode String code,
        @NotNull @NewPassword String password) {

    @Override
    public String toString() {
        return "ResetPasswordRequest[]";
    }
}
