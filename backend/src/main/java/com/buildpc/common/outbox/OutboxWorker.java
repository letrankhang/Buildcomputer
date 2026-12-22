package com.buildpc.common.outbox;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

@Component
public class OutboxWorker {

    private static final int MAX_EVENTS_PER_RUN = 20;

    private final OutboxStore store;
    private final Map<String, OutboxHandler> handlers;

    // Two handlers for one event type fail at startup.
    OutboxWorker(OutboxStore store, List<OutboxHandler> handlers) {
        this.store = store;
        this.handlers = handlers.stream().collect(Collectors.toMap(OutboxHandler::eventType, Function.identity()));
    }

    /** Processes due events one by one and returns how many were claimed. */
    public int runOnce() {
        for (int claimed = 0; claimed < MAX_EVENTS_PER_RUN; claimed++) {
            var claim = store.claimNext();
            if (claim.isEmpty()) {
                return claimed;
            }
            process(claim.get());
        }
        return MAX_EVENTS_PER_RUN;
    }

    private void process(OutboxStore.Claim claim) {
        var message = claim.message();
        try {
            var handler = handlers.get(message.eventType());
            if (handler == null) {
                throw new IllegalStateException("No outbox handler for event type " + message.eventType());
            }
            handler.handle(message);
        } catch (Exception e) {
            store.markFailed(claim, e);
            return;
        }
        store.markDone(claim);
    }
}
