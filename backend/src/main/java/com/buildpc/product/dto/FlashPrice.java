package com.buildpc.product.dto;

import java.time.Instant;

public record FlashPrice(long promotionId, long price, Instant until, int left) {
}
