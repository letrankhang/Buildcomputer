package com.buildpc.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class OrderExpiryJob {

    private static final int BATCH = 50;

    private final OrderService orders;

    @Scheduled(fixedDelayString = "1m")
    void run() {
        int cancelled;
        do {
            cancelled = orders.cancelExpired(BATCH);
        } while (cancelled == BATCH);
    }
}
