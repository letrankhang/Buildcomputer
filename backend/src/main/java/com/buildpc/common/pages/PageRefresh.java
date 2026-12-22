package com.buildpc.common.pages;

import java.net.http.HttpClient;
import java.time.Duration;

import com.buildpc.common.outbox.OutboxHandler;
import com.buildpc.common.outbox.OutboxMessage;
import com.buildpc.common.outbox.OutboxService;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

@Component
public class PageRefresh implements OutboxHandler {

    private static final String EVENT = "pages.refresh";
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private record Refresh() {
    }

    private final OutboxService outbox;
    private final PageRefreshProperties properties;
    private final RestClient web;

    PageRefresh(OutboxService outbox, PageRefreshProperties properties) {
        this.outbox = outbox;
        this.properties = properties;
        // Why: Next.js closes the connection when it is asked to upgrade to HTTP/2.
        var client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(TIMEOUT).build();
        var requests = new JdkClientHttpRequestFactory(client);
        requests.setReadTimeout(TIMEOUT);
        this.web = RestClient.builder().requestFactory(requests).build();
    }

    // Why: pages renew themselves after a minute anyway, so this is optional outside Docker.
    @Transactional(propagation = Propagation.MANDATORY)
    public void afterCommit() {
        if (!properties.webUrl().isBlank()) {
            outbox.publish(EVENT, new Refresh());
        }
    }

    @Override
    public String eventType() {
        return EVENT;
    }

    @Override
    public void handle(OutboxMessage message) {
        web.post().uri(properties.webUrl() + "/internal/revalidate")
                .header("X-Internal-Secret", properties.secret()).retrieve().toBodilessEntity();
    }
}
