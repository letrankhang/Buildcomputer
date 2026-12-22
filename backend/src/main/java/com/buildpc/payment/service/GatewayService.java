package com.buildpc.payment.service;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.buildpc.payment.client.GatewayResult;
import com.buildpc.payment.client.PaymentGateway;
import com.buildpc.payment.dto.GatewayInfo;
import com.buildpc.payment.dto.PaymentEvent;
import com.buildpc.payment.dto.PaymentOutcome;
import com.buildpc.payment.repository.PaymentStore;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import com.buildpc.payment.repository.PaymentStore.Session;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class GatewayService {

    private static final Duration FIRST_CHECK = Duration.ofMinutes(5);
    private static final Duration LAST_CHECK = Duration.ofHours(24);
    private static final int BATCH = 50;

    private final Map<String, PaymentGateway> gateways;
    private final PaymentStore store;
    private final Clock clock;
    private final Counter rejected;
    private final Counter unmatched;

    GatewayService(List<PaymentGateway> gateways, PaymentStore store, Clock clock, MeterRegistry registry) {
        this.gateways = gateways.stream().collect(Collectors.toMap(PaymentGateway::code, Function.identity()));
        this.store = store;
        this.clock = clock;
        this.rejected = registry.counter("payment.webhook.rejected");
        this.unmatched = registry.counter("payment.unmatched");
    }

    public List<GatewayInfo> all() {
        return gateways.values().stream().map(gateway -> new GatewayInfo(gateway.code(), gateway.name()))
                .sorted(Comparator.comparing(GatewayInfo::code)).toList();
    }

    @Transactional(propagation = Propagation.NEVER)
    public URI open(String provider, String orderCode, long amount, URI returnTo) {
        var gateway = gateway(provider);
        var reference = store.open(orderCode, provider, amount, clock.instant());
        return gateway.open(reference, amount, "Thanh toan don " + orderCode, returnTo);
    }

    public GatewayResult read(String provider, byte[] body, HttpHeaders headers) {
        return gateway(provider).read(body, headers).orElseThrow(() -> {
            rejected.increment();
            log.warn("Rejected a result of gateway {} with a wrong signature", provider);
            return PaymentException.wrongSignature();
        });
    }

    // Why: results can get lost on the way, so attempts without one are asked for.
    @Transactional(propagation = Propagation.NEVER)
    public Map<String, List<GatewayResult>> missedResults() {
        var now = clock.instant();
        return store.takeWaiting(now.minus(LAST_CHECK), now.minus(FIRST_CHECK), now, BATCH).stream()
                .filter(session -> gateways.containsKey(session.provider()))
                .collect(Collectors.groupingBy(Session::provider,
                        Collectors.flatMapping(session -> ask(session).stream(), Collectors.toList())));
    }

    // Why: nothing for a result that was already handled; the same one may arrive many times.
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<String> orderOfNew(String provider, GatewayResult result) {
        var session = store.session(result.reference(), provider);
        var outcome = session.isEmpty() ? PaymentOutcome.UNKNOWN_ORDER : PaymentOutcome.FAILED;
        var fresh = store.add(new PaymentEvent(provider, result.transactionId(), result.amount(), outcome,
                clock.instant()), session.map(Session::id).orElse(null));
        session.ifPresent(known -> store.finish(known.id()));
        if (fresh && session.isEmpty() && result.paid()) {
            needsAttention(provider, result, outcome);
        }
        return session.filter(known -> fresh && result.paid()).map(Session::orderCode);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void decide(String provider, GatewayResult result, PaymentOutcome outcome) {
        if (outcome != PaymentOutcome.ACCEPTED) {
            needsAttention(provider, result, outcome);
        }
        store.decide(provider, result.transactionId(), outcome);
    }

    @Transactional(readOnly = true)
    public List<PaymentEvent> events(String orderCode) {
        return store.events(orderCode);
    }

    public String name(String provider) {
        return gateway(provider).name();
    }

    private Optional<GatewayResult> ask(Session session) {
        try {
            return gateways.get(session.provider()).ask(session.id());
        } catch (RuntimeException e) {
            log.warn("Gateway {} did not answer about attempt {}", session.provider(), session.id(), e);
            return Optional.empty();
        }
    }

    private void needsAttention(String provider, GatewayResult result, PaymentOutcome outcome) {
        unmatched.increment();
        log.warn("Payment {} of gateway {} needs attention: {}", result.transactionId(), provider, outcome);
    }

    private PaymentGateway gateway(String provider) {
        return Optional.ofNullable(gateways.get(provider)).orElseThrow(PaymentException::unknownGateway);
    }
}
