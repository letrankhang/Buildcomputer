package com.buildpc.common.monitoring;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class OperationMetrics {

    private final JdbcClient jdbc;

    OperationMetrics(JdbcClient jdbc, MeterRegistry registry) {
        this.jdbc = jdbc;
        Gauge.builder("outbox.oldest.waiting", () -> seconds("select min(created_at) from outbox_event "
                + "where status = 'PENDING'")).baseUnit("seconds").register(registry);
        Gauge.builder("outbox.failed", () -> jdbc.sql("select count(*) from outbox_event where status = 'FAILED'")
                .query(Long.class).single()).register(registry);
        Gauge.builder("backup.age", () -> seconds("select coalesce(max(finished_at), 'epoch') from backup_run"))
                .baseUnit("seconds").register(registry);
    }

    private double seconds(String since) {
        return jdbc.sql("select coalesce(extract(epoch from now() - (" + since + ")), 0)::float8")
                .query(Double.class).single();
    }
}
