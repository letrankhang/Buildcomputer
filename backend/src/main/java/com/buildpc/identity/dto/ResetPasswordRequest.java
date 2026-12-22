package com.buildpc.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank(message = "Nhập email") @Size(max = 254, message = "Email quá dài") String email,
        @NotNull @OtpCode String code,
        @NotNull @NewPassword String password) {

    @Override
    public String toString() {
        return "ResetPasswordRequest[]";
    }
}
