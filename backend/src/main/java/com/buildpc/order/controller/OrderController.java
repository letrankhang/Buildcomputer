package com.buildpc.order.controller;

import java.time.Duration;
import java.util.UUID;

import org.springframework.web.bind.annotation.RequestParam;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import com.buildpc.order.dto.ReasonRequest;
import com.buildpc.order.dto.OrderSummary;
import com.buildpc.common.web.PageResponse;
import com.buildpc.common.ratelimit.RateLimiter.Limit;
import com.buildpc.common.ratelimit.RateLimiter;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.order.dto.OrderPreview;
import com.buildpc.order.dto.OrderResponse;
import com.buildpc.order.dto.PlaceOrderRequest;
import com.buildpc.order.dto.PreviewRequest;
import com.buildpc.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private static final Limit PER_USER = new Limit(20, Duration.ofHours(1));
    private static final Limit COUPONS = new Limit(100, Duration.ofHours(1));

    private final OrderService orders;
    private final RateLimiter limiter;

    @PostMapping("/preview")
    public OrderPreview preview(@CurrentUserId Long userId, @Valid @RequestBody PreviewRequest body) {
        if (body.couponCode() != null) {
            limiter.take("coupon:" + userId, COUPONS);
        }
        return orders.preview(userId, body);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@CurrentUserId Long userId, @RequestHeader("Idempotency-Key") UUID key,
            @Valid @RequestBody PlaceOrderRequest body) {
        limiter.take("order:" + userId, PER_USER);
        return orders.place(userId, key, body);
    }

    @GetMapping
    public PageResponse<OrderSummary> mine(@CurrentUserId Long userId,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return orders.ofUser(userId, page, size);
    }

    @PostMapping("/{code}/cancel")
    public OrderResponse cancel(@CurrentUserId Long userId, @PathVariable String code,
            @Valid @RequestBody ReasonRequest body) {
        return orders.cancel(userId, code, body.reason());
    }

    @GetMapping("/{code}")
    public OrderResponse one(@CurrentUserId Long userId, @PathVariable String code) {
        return orders.ofUser(userId, code);
    }
}
