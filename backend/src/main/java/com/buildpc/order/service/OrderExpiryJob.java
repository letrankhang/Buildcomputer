package com.buildpc.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class OrderExpiryJob {

    // Why: orders that share a coupon would otherwise wait for each other while they are cancelled.
    private static final int BATCH = 1;

    private final OrderService orders;

    @Scheduled(fixedDelayString = "1m")
    void run() {
        int cancelled;
        do {
            cancelled = orders.cancelExpired(BATCH);
        } while (cancelled == BATCH);
    }
}
