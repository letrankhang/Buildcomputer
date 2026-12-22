package com.buildpc.image.service;

import com.buildpc.common.outbox.OutboxHandler;
import com.buildpc.common.outbox.OutboxMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class ImageRemoval implements OutboxHandler {

    static final String EVENT = "image.removed";

    private final ImageService images;
    private final JsonMapper json;

    record Removed(String key) {
    }

    @Override
    public String eventType() {
        return EVENT;
    }

    @Override
    public void handle(OutboxMessage message) {
        images.removeFiles(json.readValue(message.payloadJson(), Removed.class).key());
    }
}
