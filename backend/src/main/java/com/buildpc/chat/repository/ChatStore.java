package com.buildpc.chat.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.buildpc.chat.dto.ChatMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ChatStore {

    public record Conversation(long id, long userId, String assignee, long customerReadId) {
    }

    public record Row(long id, long userId, String assignee, boolean waiting, String lastMessage, Instant lastMessageAt) {
    }

    private static final String CONVERSATION = "select id, user_id, assignee, customer_read_id from chat_conversation ";
    private static final String ROW = """
            select c.id, c.user_id, c.assignee, c.waiting, m.content as last_message, c.last_message_at
              from chat_conversation c
              join lateral (select content from chat_message where conversation_id = c.id
                             order by id desc limit 1) m on true
            """;
    private static final String MATCH = " where (:waiting = false or c.waiting) ";

    private final JdbcClient jdbc;

    public Optional<Conversation> ofCustomer(long userId) {
        return jdbc.sql(CONVERSATION + "where user_id = :user").param("user", userId).query(Conversation.class)
                .optional();
    }

    public Optional<Conversation> find(long id) {
        return jdbc.sql(CONVERSATION + "where id = :id").param("id", id).query(Conversation.class).optional();
    }

    public Conversation openAndLock(long userId, Instant now) {
        jdbc.sql("insert into chat_conversation (user_id, last_message_at) values (:user, :now) on conflict do nothing")
                .param("user", userId).param("now", Timestamp.from(now)).update();
        return jdbc.sql(CONVERSATION + "where user_id = :user for update").param("user", userId)
                .query(Conversation.class).single();
    }

    public Optional<Conversation> lock(long id) {
        return jdbc.sql(CONVERSATION + "where id = :id for update").param("id", id).query(Conversation.class)
                .optional();
    }

    public Optional<ChatMessage> message(long conversationId, UUID clientKey) {
        return jdbc.sql("select * from chat_message where conversation_id = :conversation and client_key = :key")
                .param("conversation", conversationId).param("key", clientKey).query(ChatStore::read).optional();
    }

    public ChatMessage add(long conversationId, UUID clientKey, String author, String content, Instant now) {
        jdbc.sql("update chat_conversation set waiting = :waiting, last_message_at = :now where id = :id")
                .param("waiting", author == null).param("now", Timestamp.from(now)).param("id", conversationId)
                .update();
        return jdbc.sql("""
                insert into chat_message (conversation_id, client_key, author, content, created_at)
                values (:conversation, :key, :author, :content, :now) returning *
                """).param("conversation", conversationId).param("key", clientKey).param("author", author)
                .param("content", content).param("now", Timestamp.from(now)).query(ChatStore::read).single();
    }

    public List<ChatMessage> latest(long conversationId, int count) {
        return jdbc.sql("""
                select * from (select * from chat_message where conversation_id = :conversation
                 order by id desc limit :count) newest order by id
                """).param("conversation", conversationId).param("count", count).query(ChatStore::read).list();
    }

    public int unread(Conversation conversation) {
        return jdbc.sql("""
                select count(*) from chat_message
                 where conversation_id = :conversation and author is not null and id > :read
                """).param("conversation", conversation.id()).param("read", conversation.customerReadId())
                .query(Integer.class).single();
    }

    public void markRead(long userId, long messageId) {
        jdbc.sql("""
                update chat_conversation c set customer_read_id = m.id from chat_message m
                 where c.user_id = :user and m.id = :message and m.conversation_id = c.id and c.customer_read_id < m.id
                """).param("user", userId).param("message", messageId).update();
    }

    public void assign(long id, String email) {
        jdbc.sql("update chat_conversation set assignee = :email where id = :id").param("email", email)
                .param("id", id).update();
    }

    public List<Row> search(boolean waiting, int page, int size) {
        return jdbc.sql(ROW + MATCH + "order by c.waiting desc, c.last_message_at desc, c.id limit :size offset :skip")
                .param("waiting", waiting).param("size", size).param("skip", (long) page * size)
                .query(Row.class).list();
    }

    public Row row(long id) {
        return jdbc.sql(ROW + "where c.id = :id").param("id", id).query(Row.class).single();
    }

    public long count(boolean waiting) {
        return jdbc.sql("select count(*) from chat_conversation c" + MATCH).param("waiting", waiting)
                .query(Long.class).single();
    }

    private static ChatMessage read(ResultSet row, int number) throws SQLException {
        var author = row.getString("author");
        return new ChatMessage(row.getLong("id"), row.getObject("client_key", UUID.class), author != null, author,
                row.getString("content"), row.getTimestamp("created_at").toInstant());
    }
}
