package com.buildpc.contact.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ContactRequest(@NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String name,
        @NotBlank @Email(message = "Email chưa đúng") @Size(max = 254) String email,
        @NotNull @Pattern(regexp = "[\\d+ .-]{0,20}", message = "Số điện thoại chưa đúng") String phone,
        @NotBlank @Size(max = 3000) String content) {
}
