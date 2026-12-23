package com.buildpc.shipping.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

import com.buildpc.shipping.dto.ParcelStep;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ParcelStore {

    private final JdbcClient jdbc;

    // Why: carriers send the same event again when an answer gets lost.
    public void add(String provider, String eventId, String trackingCode, ParcelStep step, Instant now) {
        jdbc.sql("""
                insert into shipment_event (provider, event_id, tracking_code, status, place, happened_at, received_at)
                values (:provider, :event, :tracking, :status, :place, :happened, :now) on conflict do nothing
                """).param("provider", provider).param("event", eventId).param("tracking", trackingCode)
                .param("status", step.status().name()).param("place", step.place())
                .param("happened", Timestamp.from(step.happenedAt())).param("now", Timestamp.from(now)).update();
    }

    public List<ParcelStep> journey(String provider, String trackingCode) {
        return jdbc.sql("""
                select status, place, happened_at from shipment_event
                 where provider = :provider and tracking_code = :tracking order by happened_at desc, id desc
                """).param("provider", provider).param("tracking", trackingCode).query(ParcelStep.class).list();
    }
}
