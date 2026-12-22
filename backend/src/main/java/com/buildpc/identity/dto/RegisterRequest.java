package com.buildpc.identity.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Nhập họ tên") @Size(max = 100, message = "Họ tên dài tối đa 100 ký tự")
        @Pattern(regexp = "\\P{Cc}*", message = "Họ tên có ký tự không hợp lệ") String fullName,
        @NotNull @EmailAddress String email,
        @NotNull @NewPassword String password,
        @NotNull(message = CONSENT) @AssertTrue(message = CONSENT) Boolean acceptPrivacy) {

    private static final String CONSENT = "Bạn cần đồng ý với chính sách bảo mật";

    @Override
    public String toString() {
        return "RegisterRequest[]";
    }
}
