package com.buildpc.review.dto;

import jakarta.validation.constraints.NotNull;

public record ReviewStatusRequest(@NotNull ReviewStatus status) {
}
