package com.buildpc.marketing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CampaignRequest(@NotBlank @Size(max = 150) @Pattern(regexp = "\\P{Cc}*") String subject,
        @NotBlank @Size(max = 10_000) String content) {
}
