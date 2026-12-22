package com.buildpc.content.dto;

import java.time.Instant;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BannerRequest(@NotBlank @Size(max = 150) @Pattern(regexp = "\\P{Cc}*") String title,
        @NotNull @Size(max = 300)
        @Pattern(regexp = "/(?![/\\\\])\\S*", message = "Đường dẫn bắt đầu bằng / và thuộc website này") String link,
        @NotNull @Min(0) @Max(1000) Integer position, @NotNull Boolean active, Instant startsAt, Instant endsAt) {
}
