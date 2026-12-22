package com.buildpc.marketing.service;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.audit.service.AuditService;
import com.buildpc.audit.service.AuditTarget;
import com.buildpc.common.mail.Mailer;
import com.buildpc.common.outbox.OutboxService;
import com.buildpc.common.security.Actor;
import com.buildpc.common.web.PageResponse;
import com.buildpc.marketing.dto.CampaignList;
import com.buildpc.marketing.dto.CampaignRequest;
import com.buildpc.marketing.dto.CampaignStatus;
import com.buildpc.marketing.dto.EmailCampaign;
import com.buildpc.marketing.repository.CampaignStore;
import com.buildpc.marketing.repository.ConsentStore;
import com.buildpc.setting.service.StoreSettingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignService {

    static final String BATCH = "campaign.batch";
    private static final int BATCH_SIZE = 10;
    private static final Duration BATCH_TIME = Duration.ofSeconds(60);

    record CampaignBatch(long id) {
    }

    private final CampaignStore campaigns;
    private final ConsentStore consents;
    private final ActorDirectory accounts;
    private final StoreSettingService settings;
    private final MarketingProperties properties;
    private final Mailer mailer;
    private final OutboxService outbox;
    private final AuditService audit;
    private final TransactionOperations transactions;
    private final Clock clock;

    @Transactional(readOnly = true)
    public CampaignList all(int page, int size) {
        return new CampaignList(consents.count(), new PageResponse<>(campaigns.all(page, size), page, size,
                campaigns.count()));
    }

    @Transactional
    public void add(CampaignRequest request) {
        campaigns.add(request, clock.instant());
    }

    @Transactional
    public void update(long id, CampaignRequest request) {
        if (!campaigns.update(id, request)) {
            throw MarketingException.wrongStatus();
        }
    }

    @Transactional(propagation = Propagation.NEVER)
    public void test(long staff, long id) {
        var campaign = campaigns.find(id).orElseThrow(() -> MarketingException.notFound("email này"));
        send(campaign, staff, new UUID(0, 0));
    }

    @Transactional
    public void start(Actor actor, long id) {
        if (!campaigns.start(id, clock.instant())) {
            throw MarketingException.wrongStatus();
        }
        record(actor, id, CampaignStatus.SENDING);
        outbox.publish(BATCH, new CampaignBatch(id));
    }

    @Transactional
    public void stop(Actor actor, long id) {
        if (!campaigns.end(id, CampaignStatus.STOPPED)) {
            throw MarketingException.wrongStatus();
        }
        record(actor, id, CampaignStatus.STOPPED);
    }

    // Why: small batches let order mails go out between them.
    @Transactional(propagation = Propagation.NEVER)
    public void sendBatch(long id) {
        var until = clock.instant().plus(BATCH_TIME);
        int sent = 0;
        int failed = 0;
        for (var userId : campaigns.waiting(id, BATCH_SIZE)) {
            var campaign = campaigns.find(id).orElseThrow();
            if (campaign.status() != CampaignStatus.SENDING || clock.instant().isAfter(until)) {
                break;
            }
            var token = campaigns.claim(id, userId);
            if (token.isEmpty()) {
                continue;
            }
            try {
                send(campaign, userId, token.get());
                sent++;
            } catch (RuntimeException e) {
                campaigns.failed(id, userId);
                failed++;
                log.warn("Campaign {} was not sent to account {}", id, userId, e);
            }
        }
        if (failed > 0 && sent == 0) {
            throw new IllegalStateException("No mail of campaign " + id + " could be sent");
        }
        transactions.executeWithoutResult(status -> next(id));
    }

    private void next(long id) {
        if (campaigns.waiting(id, 1).isEmpty()) {
            campaigns.end(id, CampaignStatus.DONE);
        } else if (campaigns.find(id).orElseThrow().status() == CampaignStatus.SENDING) {
            outbox.publish(BATCH, new CampaignBatch(id));
        }
    }

    private void send(EmailCampaign campaign, long userId, UUID token) {
        var shop = settings.info().name();
        mailer.send(accounts.email(userId), "[QC] " + campaign.subject(), """
                %s

                --
                %s gửi email này vì bạn đã đồng ý nhận tin khuyến mãi.
                Hủy nhận tin: %s/huy-nhan-tin?ma=%s
                """.formatted(campaign.content(), shop, properties.siteUrl(), token));
    }

    private void record(Actor actor, long id, CampaignStatus status) {
        var subject = campaigns.find(id).orElseThrow().subject();
        audit.record(actor, "CAMPAIGN_CHANGED", new AuditTarget("CAMPAIGN", id, subject), null,
                Map.of("status", status));
    }
}
