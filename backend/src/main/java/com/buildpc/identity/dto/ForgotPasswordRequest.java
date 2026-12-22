package com.buildpc.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ForgotPasswordRequest(
        @NotBlank(message = "Nhập email") @Email(message = "Email chưa đúng")
        @Size(max = 254, message = "Email quá dài") String email) {
}
