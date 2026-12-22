package com.buildpc.common.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OutboxBackoffTest {

    @ParameterizedTest
    @CsvSource({"1,30", "2,60", "7,1920", "8,3600", "10,3600"})
    void backoff_values(int attempt, long seconds) {
        assertThat(OutboxStore.backoff(attempt)).isEqualTo(Duration.ofSeconds(seconds));
    }
}
