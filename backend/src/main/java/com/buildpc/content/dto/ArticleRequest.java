package com.buildpc.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ArticleRequest(@NotBlank @Size(max = 200) @Pattern(regexp = "\\P{Cc}*") String title,
        @NotBlank @Size(max = 300) String summary,
        @NotBlank @Size(max = 200_000) String content,
        @NotNull Boolean published) {
}
