package com.buildpc.invoice.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.buildpc.invoice.dto.AdminEInvoice;
import com.buildpc.invoice.dto.InvoiceKind;
import com.buildpc.invoice.dto.InvoiceStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class EInvoiceStore {

    public record Row(AdminEInvoice invoice, long userId, UUID key) {
    }

    private static final String MATCH = """
             where (:status = '' or status = :status)
               and (:text = '' or order_code = upper(:text) or number = upper(:text))
            """;

    private final JdbcClient jdbc;

    public long addOriginal(String orderCode, long userId, long amount, Instant now) {
        return jdbc.sql("""
                insert into e_invoice (order_code, user_id, kind, amount, status, created_at)
                values (:order, :user, 'ORIGINAL', :amount, 'PENDING', :now) returning id
                """).param("order", orderCode).param("user", userId).param("amount", amount)
                .param("now", Timestamp.from(now)).query(Long.class).single();
    }

    // Why: nothing for an order that was completed before the shop had e-invoices.
    public Optional<Long> addAdjustment(String orderCode, long refundId, long amount, Instant now) {
        return jdbc.sql("""
                insert into e_invoice (order_code, user_id, kind, refund_id, amount, status, created_at)
                select order_code, user_id, 'ADJUSTMENT', :refund, :amount, 'PENDING', :now
                  from e_invoice where order_code = :order and kind = 'ORIGINAL'
                on conflict do nothing returning id
                """).param("order", orderCode).param("refund", refundId).param("amount", -amount)
                .param("now", Timestamp.from(now)).query(Long.class).optional();
    }

    public Optional<Row> claim(long id, Instant now, Instant until) {
        return jdbc.sql("""
                update e_invoice set busy_until = :until
                 where id = :id and status <> 'ISSUED' and (busy_until is null or busy_until < :now)
                returning *
                """).param("id", id).param("now", Timestamp.from(now)).param("until", Timestamp.from(until))
                .query(EInvoiceStore::read).optional();
    }

    public void issued(long id, String number, Instant issuedAt) {
        jdbc.sql("""
                update e_invoice set status = 'ISSUED', number = :number, issued_at = :at, error = '', busy_until = null
                 where id = :id
                """).param("number", number).param("at", Timestamp.from(issuedAt)).param("id", id).update();
    }

    public void failed(long id, String error) {
        jdbc.sql("""
                update e_invoice set status = 'FAILED', error = left(:error, 500), busy_until = null
                 where id = :id and status <> 'ISSUED'
                """).param("error", error).param("id", id).update();
    }

    public Optional<Row> find(long id) {
        return jdbc.sql("select * from e_invoice where id = :id").param("id", id).query(EInvoiceStore::read).optional();
    }

    public Optional<Row> original(String orderCode) {
        return jdbc.sql("select * from e_invoice where order_code = :order and kind = 'ORIGINAL'")
                .param("order", orderCode).query(EInvoiceStore::read).optional();
    }

    public List<Row> issuedOf(String orderCode, long userId) {
        return jdbc.sql("""
                select * from e_invoice where order_code = :order and user_id = :user and status = 'ISSUED' order by id
                """).param("order", orderCode).param("user", userId).query(EInvoiceStore::read).list();
    }

    public List<Row> search(String text, String status, int page, int size) {
        return jdbc.sql("select * from e_invoice" + MATCH + "order by id desc limit :size offset :skip")
                .param("status", status).param("text", text).param("size", size).param("skip", (long) page * size)
                .query(EInvoiceStore::read).list();
    }

    public long count(String text, String status) {
        return jdbc.sql("select count(*) from e_invoice" + MATCH).param("status", status).param("text", text)
                .query(Long.class).single();
    }

    private static Row read(ResultSet row, int number) throws SQLException {
        var issuedAt = row.getTimestamp("issued_at");
        return new Row(new AdminEInvoice(row.getLong("id"), row.getString("order_code"),
                InvoiceKind.valueOf(row.getString("kind")), InvoiceStatus.valueOf(row.getString("status")),
                row.getLong("amount"), row.getString("number"), issuedAt == null ? null : issuedAt.toInstant(),
                row.getString("error"), row.getTimestamp("created_at").toInstant()), row.getLong("user_id"),
                row.getObject("request_key", UUID.class));
    }
}
