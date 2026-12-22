package com.buildpc.payment.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.buildpc.payment.dto.PaymentEvent;
import com.buildpc.payment.dto.PaymentOutcome;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class PaymentStore {

    public record Session(long id, String orderCode, String provider) {
    }

    private static final String SESSION = "select id, order_code, provider from payment_session ";

    private final JdbcClient jdbc;

    public long open(String orderCode, String provider, long amount, Instant now) {
        return jdbc.sql("""
                insert into payment_session (order_code, provider, amount, created_at)
                values (:code, :provider, :amount, :now) returning id
                """).param("code", orderCode).param("provider", provider).param("amount", amount)
                .param("now", Timestamp.from(now)).query(Long.class).single();
    }

    public Optional<Session> session(long id, String provider) {
        return jdbc.sql(SESSION + "where id = :id and provider = :provider").param("id", id)
                .param("provider", provider).query(Session.class).optional();
    }

    public List<Session> takeWaiting(Instant after, Instant before, Instant now, int size) {
        return jdbc.sql("""
                update payment_session set checked_at = :now where id in (
                    select id from payment_session
                     where not finished and created_at between :after and :before
                       and (checked_at is null or checked_at <= :before)
                     order by created_at limit :size for update skip locked)
                returning id, order_code, provider
                """).param("now", Timestamp.from(now)).param("after", Timestamp.from(after))
                .param("before", Timestamp.from(before)).param("size", size).query(Session.class).list();
    }

    public void finish(long id) {
        jdbc.sql("update payment_session set finished = true where id = :id").param("id", id).update();
    }

    public boolean add(PaymentEvent event, Long sessionId) {
        return jdbc.sql("""
                insert into payment_event (provider, transaction_id, session_id, amount, outcome, received_at)
                values (:provider, :transaction, :session, :amount, :outcome, :now) on conflict do nothing
                """).param("provider", event.provider()).param("transaction", event.transactionId())
                .param("session", sessionId).param("amount", event.amount()).param("outcome", event.outcome().name())
                .param("now", Timestamp.from(event.receivedAt())).update() == 1;
    }

    public void decide(String provider, String transactionId, PaymentOutcome outcome) {
        jdbc.sql("""
                update payment_event set outcome = :outcome where provider = :provider and transaction_id = :transaction
                """).param("outcome", outcome.name()).param("provider", provider).param("transaction", transactionId)
                .update();
    }

    public List<PaymentEvent> events(String orderCode) {
        return jdbc.sql("""
                select e.provider, e.transaction_id, e.amount, e.outcome, e.received_at
                  from payment_event e join payment_session s on s.id = e.session_id
                 where s.order_code = :code order by e.id
                """).param("code", orderCode).query(PaymentEvent.class).list();
    }
}
