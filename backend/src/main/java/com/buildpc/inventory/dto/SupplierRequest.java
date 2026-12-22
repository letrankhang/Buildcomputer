package com.buildpc.inventory.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SupplierRequest(@NotBlank @Size(max = 200) @Pattern(regexp = "\\P{Cc}*") String name,
        @NotNull @Pattern(regexp = "[0-9+(). -]{0,20}", message = "Số điện thoại chưa đúng") String phone,
        @NotNull @Email(message = "Email chưa đúng") @Size(max = 254) String email,
        @NotNull @Size(max = 300) @Pattern(regexp = "\\P{Cc}*") String address, @NotNull @Size(max = 500) @Pattern(regexp = "\\P{Cc}*") String note,
        @NotNull Boolean active) {
}
