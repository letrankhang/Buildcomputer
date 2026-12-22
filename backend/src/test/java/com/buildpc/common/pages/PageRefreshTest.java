package com.buildpc.common.pages;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

class PageRefreshTest {

    private final AtomicReference<String> request = new AtomicReference<>();
    private HttpServer web;
    private int answer = 204;

    @BeforeEach
    void setUp() throws Exception {
        web = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        web.createContext("/", exchange -> {
            request.set(exchange.getRequestMethod() + " " + exchange.getRequestURI() + " "
                    + exchange.getRequestHeaders().getFirst("X-Internal-Secret")
                    + (exchange.getRequestHeaders().containsKey("Upgrade") ? " upgrade" : ""));
            exchange.sendResponseHeaders(answer, -1);
            exchange.close();
        });
        web.start();
    }

    @AfterEach
    void tearDown() {
        web.stop(0);
    }

    @Test
    void the_website_is_told_with_the_secret() {
        refresh().handle(null);
        assertThat(request).hasValue("POST /internal/revalidate s3cret");
    }

    @Test
    void a_refusal_is_an_error_so_the_outbox_tries_again() {
        answer = 401;
        assertThatThrownBy(() -> refresh().handle(null)).isInstanceOf(RestClientException.class);
    }

    @Test
    void without_an_address_nothing_is_sent() {
        new PageRefresh(null, new PageRefreshProperties("", "")).afterCommit();
        assertThat(request).hasNullValue();
    }

    private PageRefresh refresh() {
        return new PageRefresh(null,
                new PageRefreshProperties("http://127.0.0.1:" + web.getAddress().getPort(), "s3cret"));
    }
}
