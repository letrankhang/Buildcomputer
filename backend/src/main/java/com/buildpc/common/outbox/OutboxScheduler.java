package com.buildpc.common.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "outbox.worker.enabled", matchIfMissing = true)
@RequiredArgsConstructor
class OutboxScheduler {

    private final OutboxWorker worker;

    @Scheduled(fixedDelayString = "2s")
    void run() {
        worker.runOnce();
    }
}
