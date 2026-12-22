package com.buildpc.warranty.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.buildpc.warranty.dto.RepairLog;
import com.buildpc.warranty.dto.ReturnCause;
import com.buildpc.warranty.dto.TicketKind;
import com.buildpc.warranty.dto.WarrantyStatus;
import com.buildpc.warranty.dto.WarrantyTicketRequest;
import com.buildpc.warranty.dto.WarrantyTicketSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class WarrantyTicketStore {

    public record Ticket(long id, long itemId, TicketKind kind, ReturnCause cause, WarrantyStatus status, int quantity,
            String description, String result, boolean goodsBack, Instant createdAt) {
    }

    private static final String SUMMARY = """
            select t.id, t.kind, t.status, t.created_at, i.order_code, i.name, i.serial
              from warranty_ticket t join warranty_item i on i.id = t.item_id
            """;
    private static final String MATCH = """
             where (:status = '' or t.status = :status)
               and (:text = '' or i.serial = upper(:text) or i.order_code = upper(:text) or i.phone = :phone)
            """;

    private final JdbcClient jdbc;

    public Optional<Long> open(WarrantyTicketRequest request, Instant now) {
        return jdbc.sql("""
                insert into warranty_ticket (item_id, kind, cause, status, quantity, description, created_at)
                values (:item, :kind, :cause, 'RECEIVED', :quantity, :description, :now)
                on conflict do nothing returning id
                """).param("item", request.itemId()).param("kind", request.kind().name())
                .param("cause", request.cause() == null ? null : request.cause().name(), Types.VARCHAR)
                .param("quantity", request.quantity()).param("description", request.description().strip())
                .param("now", Timestamp.from(now)).query(Long.class).optional();
    }

    public Optional<Ticket> find(long id) {
        return jdbc.sql("select * from warranty_ticket where id = :id").param("id", id).query(Ticket.class).optional();
    }

    public Optional<Ticket> lock(long id) {
        return jdbc.sql("select * from warranty_ticket where id = :id for update").param("id", id).query(Ticket.class)
                .optional();
    }

    public void move(long id, WarrantyStatus status, String result) {
        jdbc.sql("update warranty_ticket set status = :status, result = :result where id = :id")
                .param("status", status.name()).param("result", result).param("id", id).update();
    }

    public void goodsBack(long id) {
        jdbc.sql("update warranty_ticket set goods_back = true where id = :id").param("id", id).update();
    }

    public List<WarrantyTicketSummary> ofUser(long userId, int size) {
        return jdbc.sql(SUMMARY + "where i.user_id = :user order by t.id desc limit :size").param("user", userId)
                .param("size", size).query(WarrantyTicketStore::summary).list();
    }

    public List<WarrantyTicketSummary> search(String text, String status, int page, int size) {
        return jdbc.sql(SUMMARY + MATCH + "order by t.id desc limit :size offset :skip").param("status", status)
                .param("text", text).param("phone", text.replaceAll("[ .-]", "")).param("size", size)
                .param("skip", (long) page * size).query(WarrantyTicketStore::summary).list();
    }

    public long count(String text, String status) {
        return jdbc.sql("select count(*) from warranty_ticket t join warranty_item i on i.id = t.item_id " + MATCH)
                .param("status", status).param("text", text).param("phone", text.replaceAll("[ .-]", ""))
                .query(Long.class).single();
    }

    // Why: the repairs of a replaced product belong to the history of the one that took its place.
    public List<WarrantyTicketSummary> earlier(Ticket ticket) {
        return jdbc.sql("""
                with recursive chain as (
                    select id, replaces from warranty_item where id = :item
                    union all
                    select i.id, i.replaces from warranty_item i join chain c on i.id = c.replaces)
                """ + SUMMARY + "where t.item_id in (select id from chain) and t.id < :ticket order by t.id desc")
                .param("item", ticket.itemId()).param("ticket", ticket.id()).query(WarrantyTicketStore::summary).list();
    }

    public void addLog(long id, String note, String by, Instant now) {
        jdbc.sql("insert into repair_log (ticket_id, note, created_by, created_at) values (:id, :note, :by, :now)")
                .param("id", id).param("note", note).param("by", by).param("now", Timestamp.from(now)).update();
    }

    public List<RepairLog> logs(long id) {
        return jdbc.sql("select note, created_by, created_at from repair_log where ticket_id = :id order by id")
                .param("id", id).query((row, number) -> new RepairLog(row.getString(1), row.getString(2),
                        row.getTimestamp(3).toInstant())).list();
    }

    public List<String> photos(long id) {
        return jdbc.sql("select file_key from warranty_photo where ticket_id = :id order by id").param("id", id)
                .query(String.class).list();
    }

    public void addPhoto(long id, String key) {
        jdbc.sql("insert into warranty_photo (ticket_id, file_key) values (:id, :key)").param("id", id)
                .param("key", key).update();
    }

    private static WarrantyTicketSummary summary(ResultSet row, int number) throws SQLException {
        var kind = TicketKind.valueOf(row.getString("kind"));
        return new WarrantyTicketSummary(row.getLong("id"), kind.code(row.getLong("id")), kind,
                WarrantyStatus.valueOf(row.getString("status")), row.getString("order_code"), row.getString("name"),
                row.getString("serial"), row.getTimestamp("created_at").toInstant());
    }
}
