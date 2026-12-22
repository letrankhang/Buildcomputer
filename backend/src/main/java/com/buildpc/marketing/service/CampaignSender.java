package com.buildpc.marketing.service;

import com.buildpc.common.outbox.OutboxHandler;
import com.buildpc.common.outbox.OutboxMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class CampaignSender implements OutboxHandler {

    private final CampaignService campaigns;
    private final JsonMapper json;

    @Override
    public String eventType() {
        return CampaignService.BATCH;
    }

    @Override
    public void handle(OutboxMessage message) {
        campaigns.sendBatch(json.readValue(message.payloadJson(), CampaignService.CampaignBatch.class).id());
    }
}
