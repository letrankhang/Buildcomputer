package com.buildpc.identity.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Nhập họ tên") @Size(max = 100, message = "Họ tên dài tối đa 100 ký tự") String fullName,
        @NotBlank(message = "Nhập email") @Email(message = "Email chưa đúng")
        @Size(max = 254, message = "Email quá dài") String email,
        @NotNull @NewPassword String password,
        @NotNull(message = CONSENT) @AssertTrue(message = CONSENT) Boolean acceptPrivacy) {

    private static final String CONSENT = "Bạn cần đồng ý với chính sách bảo mật";

    @Override
    public String toString() {
        return "RegisterRequest[]";
    }
}
