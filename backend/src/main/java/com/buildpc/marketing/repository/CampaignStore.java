package com.buildpc.marketing.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.buildpc.marketing.dto.CampaignRequest;
import com.buildpc.marketing.dto.CampaignStatus;
import com.buildpc.marketing.dto.EmailCampaign;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CampaignStore {

    private static final int MAX_ATTEMPTS = 3;
    private static final String VIEW = """
            select c.*, (select count(*) from email_delivery d where d.campaign_id = c.id and d.status = 'SENT') as sent,
                   (select count(*) from email_delivery d where d.campaign_id = c.id and d.status = 'FAILED') as failed
              from email_campaign c
            """;

    private final JdbcClient jdbc;

    public long add(CampaignRequest campaign, Instant now) {
        return jdbc.sql("""
                insert into email_campaign (subject, content, status, created_at)
                values (:subject, :content, 'DRAFT', :now) returning id
                """).param("subject", campaign.subject().strip()).param("content", campaign.content().strip())
                .param("now", Timestamp.from(now)).query(Long.class).single();
    }

    public boolean update(long id, CampaignRequest campaign) {
        return jdbc.sql("update email_campaign set subject = :subject, content = :content "
                + "where id = :id and status = 'DRAFT'").param("subject", campaign.subject().strip())
                .param("content", campaign.content().strip()).param("id", id).update() == 1;
    }

    public boolean start(long id, Instant now) {
        return jdbc.sql("update email_campaign set status = 'SENDING', started_at = coalesce(started_at, :now) "
                + "where id = :id and status in ('DRAFT', 'STOPPED')").param("id", id)
                .param("now", Timestamp.from(now)).update() == 1;
    }

    public boolean end(long id, CampaignStatus status) {
        return jdbc.sql("update email_campaign set status = :status where id = :id and status = 'SENDING'")
                .param("status", status.name()).param("id", id).update() == 1;
    }

    public Optional<EmailCampaign> find(long id) {
        return jdbc.sql(VIEW + "where c.id = :id").param("id", id).query(CampaignStore::read).optional();
    }

    public List<EmailCampaign> all(int page, int size) {
        return jdbc.sql(VIEW + "order by c.id desc limit :size offset :skip").param("size", size)
                .param("skip", (long) page * size).query(CampaignStore::read).list();
    }

    public long count() {
        return jdbc.sql("select count(*) from email_campaign").query(Long.class).single();
    }

    public List<Long> waiting(long id, int limit) {
        return jdbc.sql("""
                select c.user_id from marketing_consent c
                  left join email_delivery d on d.campaign_id = :id and d.user_id = c.user_id
                 where c.withdrawn_at is null and (d.user_id is null or d.status = 'FAILED' and d.attempts < :max)
                 order by coalesce(d.attempts, 0), c.user_id limit :limit
                """).param("id", id).param("max", MAX_ATTEMPTS).param("limit", limit).query(Long.class).list();
    }

    // Why: marked as sent first, so a crash can lose one advertisement but never repeats one.
    public Optional<UUID> claim(long id, long userId) {
        return jdbc.sql("""
                with claimed as (
                    insert into email_delivery as d (campaign_id, user_id, status, attempts)
                    select :id, user_id, 'SENT', 1 from marketing_consent
                     where user_id = :user and withdrawn_at is null
                    on conflict (campaign_id, user_id) do update set status = 'SENT', attempts = d.attempts + 1
                     where d.status = 'FAILED'
                    returning user_id)
                select token from marketing_consent join claimed using (user_id)
                """).param("id", id).param("user", userId).query(UUID.class).optional();
    }

    public void failed(long id, long userId) {
        jdbc.sql("update email_delivery set status = 'FAILED' where campaign_id = :id and user_id = :user")
                .param("id", id).param("user", userId).update();
    }

    private static EmailCampaign read(ResultSet row, int number) throws SQLException {
        var startedAt = row.getTimestamp("started_at");
        return new EmailCampaign(row.getLong("id"), row.getString("subject"), row.getString("content"),
                CampaignStatus.valueOf(row.getString("status")), row.getLong("sent"), row.getLong("failed"),
                row.getTimestamp("created_at").toInstant(), startedAt == null ? null : startedAt.toInstant());
    }
}
