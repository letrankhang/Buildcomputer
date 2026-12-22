package com.buildpc.contact.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

import com.buildpc.contact.dto.ContactMessage;
import com.buildpc.contact.dto.ContactRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ContactStore {

    private static final String MATCH = " where (:handled = (handled_at is not null)) ";

    private final JdbcClient jdbc;

    public void add(ContactRequest message, Instant now) {
        jdbc.sql("""
                insert into contact_message (name, email, phone, content, created_at)
                values (:name, :email, :phone, :content, :now)
                """).param("name", message.name().strip()).param("email", message.email())
                .param("phone", message.phone()).param("content", message.content().strip())
                .param("now", Timestamp.from(now)).update();
    }

    public List<ContactMessage> search(boolean handled, int page, int size) {
        return jdbc.sql("select * from contact_message" + MATCH + "order by id desc limit :size offset :skip")
                .param("handled", handled).param("size", size).param("skip", (long) page * size)
                .query(ContactStore::read).list();
    }

    public long count(boolean handled) {
        return jdbc.sql("select count(*) from contact_message" + MATCH).param("handled", handled)
                .query(Long.class).single();
    }

    public boolean handle(long id, String note, String by, Instant now) {
        return jdbc.sql("""
                update contact_message set note = :note, handled_by = :by, handled_at = :now
                 where id = :id and handled_at is null
                """).param("note", note).param("by", by).param("now", Timestamp.from(now)).param("id", id)
                .update() == 1;
    }

    private static ContactMessage read(ResultSet row, int number) throws SQLException {
        var handledAt = row.getTimestamp("handled_at");
        return new ContactMessage(row.getLong("id"), row.getString("name"), row.getString("email"),
                row.getString("phone"), row.getString("content"), row.getTimestamp("created_at").toInstant(),
                row.getString("note"), row.getString("handled_by"), handledAt == null ? null : handledAt.toInstant());
    }
}
