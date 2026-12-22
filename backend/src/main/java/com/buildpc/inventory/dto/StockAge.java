package com.buildpc.inventory.dto;

import java.time.Instant;

public record StockAge(long variantId, int quantity, Instant lastMoved) {
}
