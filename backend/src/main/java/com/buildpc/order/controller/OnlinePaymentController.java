package com.buildpc.order.controller;

import java.time.Duration;
import java.util.List;

import com.buildpc.common.ratelimit.RateLimiter;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.order.dto.PaymentSessionRequest;
import com.buildpc.order.dto.PaymentSession;
import com.buildpc.order.service.OnlinePayments;
import com.buildpc.payment.dto.GatewayInfo;
import com.buildpc.payment.service.GatewayService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import com.buildpc.common.ratelimit.RateLimiter.Limit;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class OnlinePaymentController {

    private static final Limit PER_USER = new Limit(30, Duration.ofHours(1));

    private final OnlinePayments payments;
    private final GatewayService gateways;
    private final RateLimiter limiter;

    @GetMapping("/payments/gateways")
    public List<GatewayInfo> gateways() {
        return gateways.all();
    }

    @PostMapping("/payments/{code}/session")
    public PaymentSession open(@CurrentUserId Long me, @PathVariable String code,
            @Valid @RequestBody PaymentSessionRequest body) {
        limiter.take("pay:" + me, PER_USER);
        return new PaymentSession(payments.open(me, code, body.provider()));
    }

    @Hidden
    @PostMapping("/webhooks/payments/{provider}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void receive(@PathVariable String provider, @RequestBody byte[] body, @RequestHeader HttpHeaders headers) {
        payments.receive(provider, body, headers);
    }
}
