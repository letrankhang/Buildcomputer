package com.buildpc.order.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record InvoiceInfo(
        @NotBlank @Size(max = 200) @Pattern(regexp = "\\P{Cc}*") String name,
        @NotNull @Pattern(regexp = "\\d{10}(-\\d{3})?|\\d{12}", message = "Mã số thuế gồm 10, 12 hoặc 13 số")
        String taxCode,
        @NotBlank @Size(max = 300) @Pattern(regexp = "\\P{Cc}*") String address,
        @NotBlank @Email(message = "Email chưa đúng") @Size(max = 254) String email) {
}
