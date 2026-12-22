package com.buildpc.common.monitoring;

import static org.assertj.core.api.Assertions.assertThat;

import com.buildpc.IntegrationTest;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class OperationMetricsTest {

    @Autowired MeterRegistry registry;
    @Autowired JdbcTemplate jdbc;

    @Test
    void a_stuck_message_and_a_missing_backup_can_be_seen() {
        jdbc.update("delete from outbox_event");
        assertThat(value("outbox.oldest.waiting")).isZero();
        assertThat(value("backup.age")).isGreaterThan(1_000_000_000);
        jdbc.update("insert into outbox_event (event_type, payload, created_at) values ('x', '{}', now() - "
                + "interval '10 minutes')");
        jdbc.update("insert into outbox_event (event_type, payload, status) values ('x', '{}', 'FAILED')");
        jdbc.update("insert into backup_run default values");
        assertThat(value("outbox.oldest.waiting")).isBetween(599.0, 700.0);
        assertThat(value("outbox.failed")).isEqualTo(1);
        assertThat(value("backup.age")).isLessThan(60);
    }

    private double value(String name) {
        return registry.get(name).gauge().value();
    }
}
