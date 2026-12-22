package com.buildpc.marketing.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record EmailCampaign(@NotNull Long id, @NotNull String subject, @NotNull String content,
        @NotNull CampaignStatus status, @NotNull Long sent, @NotNull Long failed, @NotNull Instant createdAt,
        Instant startedAt) {
}
