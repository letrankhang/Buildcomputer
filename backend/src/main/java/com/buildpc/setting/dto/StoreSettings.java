package com.buildpc.setting.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StoreSettings(
        @NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String name,
        @NotNull @Pattern(regexp = "[0-9+ .()-]{0,20}", message = "Số điện thoại chưa đúng") String hotline,
        @NotNull @Email(message = "Email chưa đúng") @Size(max = 254) String email,
        @NotNull @Size(max = 300) @Pattern(regexp = "\\P{Cc}*") String address,
        @NotNull @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String bankName,
        @NotNull @Pattern(regexp = "[A-Za-z0-9]{0,30}", message = "Số tài khoản chỉ gồm chữ và số")
        String bankAccount,
        @NotNull @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String bankOwner,
        @NotNull @Min(1) @Max(168) Integer transferHours,
        @Min(0) @Max(100_000_000) Long assemblyFee,
        @NotNull Integer version) {
}
