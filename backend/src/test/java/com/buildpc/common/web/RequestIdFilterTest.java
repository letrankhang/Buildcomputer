package com.buildpc.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();
    private final AtomicReference<String> seenInMdc = new AtomicReference<>();
    private final FilterChain chain = (req, res) -> seenInMdc.set(MDC.get(RequestIdFilter.MDC_KEY));

    private String run(String incoming) throws Exception {
        var request = new MockHttpServletRequest();
        if (incoming != null) {
            request.addHeader(RequestIdFilter.HEADER, incoming);
        }
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, chain);
        return response.getHeader(RequestIdFilter.HEADER);
    }

    @Test
    void valid_request_id_is_kept() throws Exception {
        assertThat(run("abc12345-x")).isEqualTo("abc12345-x");
        assertThat(seenInMdc).hasValue("abc12345-x");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "short", "bad id\t!", "abc12345\nforged log line",
            "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"}) // 65 characters
    void bad_request_id_is_replaced(String incoming) throws Exception {
        var id = run(incoming);
        assertThat(UUID.fromString(id)).hasToString(id);
        assertThat(seenInMdc).hasValue(id);
    }

    @Test
    void mdc_is_cleared_after_request() throws Exception {
        run("abc12345-x");
        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
    }

    @Test
    void mdc_is_cleared_when_request_fails() {
        FilterChain failing = (req, res) -> {
            throw new ServletException("boom");
        };
        assertThatThrownBy(() -> filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), failing))
                .isInstanceOf(ServletException.class);
        assertThat(MDC.get(RequestIdFilter.MDC_KEY)).isNull();
    }
}
