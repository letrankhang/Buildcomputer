package com.buildpc.shipping.client;

import java.time.Instant;

import com.buildpc.shipping.dto.ParcelStatus;

public record CarrierEvent(String eventId, String trackingCode, ParcelStatus status, String place,
        Instant happenedAt) {
}
