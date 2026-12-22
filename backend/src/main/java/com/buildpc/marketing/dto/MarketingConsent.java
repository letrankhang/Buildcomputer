package com.buildpc.marketing.dto;

import jakarta.validation.constraints.NotNull;

public record MarketingConsent(@NotNull Boolean subscribed) {
}
