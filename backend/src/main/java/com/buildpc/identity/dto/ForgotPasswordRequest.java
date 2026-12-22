package com.buildpc.identity.dto;

import jakarta.validation.constraints.NotNull;

public record ForgotPasswordRequest(@NotNull @EmailAddress String email) {
}
