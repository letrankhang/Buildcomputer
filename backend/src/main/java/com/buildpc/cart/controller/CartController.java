package com.buildpc.cart.controller;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.List;

import com.buildpc.cart.dto.AddToCartRequest;
import com.buildpc.cart.dto.CartResponse;
import com.buildpc.cart.dto.MergeResponse;
import com.buildpc.cart.dto.QuantityRequest;
import com.buildpc.cart.service.CartOwner;
import com.buildpc.cart.service.CartService;
import com.buildpc.common.ratelimit.RateLimiter;
import com.buildpc.common.ratelimit.RateLimiter.Limit;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.common.security.WebOriginGuard;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
public class CartController {

    private static final String COOKIE = "guest_cart";
    private static final Limit NEW_CARTS = new Limit(200, Duration.ofHours(1));

    private final CartService carts;
    private final WebOriginGuard origins;
    private final RateLimiter limiter;
    private final SecureRandom random = new SecureRandom();

    @GetMapping
    public CartResponse view(@AuthenticationPrincipal Jwt user,
            @CookieValue(name = COOKIE, required = false) String guestKey) {
        return carts.view(owner(user, guestKey));
    }

    @PostMapping("/items")
    public CartResponse add(@AuthenticationPrincipal Jwt user, @Valid @RequestBody AddToCartRequest body,
            @CookieValue(name = COOKIE, required = false) String guestKey,
            @RequestHeader(name = HttpHeaders.ORIGIN, required = false) String origin,
            HttpServletRequest request, HttpServletResponse response) {
        origins.check(origin);
        var owner = owner(user, guestKey);
        if (owner.userId() == null) {
            owner = new CartOwner(null, guestKey == null ? newKey(request) : guestKey);
            setCookie(response, owner.guestKey(), CartService.GUEST_CART_LIFE);
        }
        carts.add(owner, body.variantId(), body.quantity());
        return carts.view(owner);
    }

    @PutMapping("/items/{variantId}")
    public CartResponse change(@AuthenticationPrincipal Jwt user, @PathVariable long variantId,
            @Valid @RequestBody QuantityRequest body,
            @CookieValue(name = COOKIE, required = false) String guestKey,
            @RequestHeader(name = HttpHeaders.ORIGIN, required = false) String origin) {
        origins.check(origin);
        carts.change(owner(user, guestKey), variantId, body.quantity());
        return carts.view(owner(user, guestKey));
    }

    @DeleteMapping("/items/{variantId}")
    public CartResponse remove(@AuthenticationPrincipal Jwt user, @PathVariable long variantId,
            @CookieValue(name = COOKIE, required = false) String guestKey,
            @RequestHeader(name = HttpHeaders.ORIGIN, required = false) String origin) {
        origins.check(origin);
        carts.remove(owner(user, guestKey), List.of(variantId));
        return carts.view(owner(user, guestKey));
    }

    @DeleteMapping("/assemblies/{id}")
    public CartResponse removeAssembly(@CurrentUserId Long userId, @PathVariable long id) {
        return carts.removeAssembly(userId, id);
    }

    @PostMapping("/merge")
    public MergeResponse merge(@CurrentUserId Long userId,
            @CookieValue(name = COOKIE, required = false) String guestKey,
            @RequestHeader(name = HttpHeaders.ORIGIN, required = false) String origin,
            HttpServletResponse response) {
        origins.check(origin);
        var merged = carts.merge(userId, guestKey);
        if (guestKey != null) {
            setCookie(response, "", Duration.ZERO);
        }
        return merged;
    }

    private static CartOwner owner(Jwt user, String guestKey) {
        return user == null ? new CartOwner(null, guestKey) : new CartOwner(Long.valueOf(user.getSubject()), null);
    }

    private String newKey(HttpServletRequest request) {
        limiter.take("cart-ip:" + request.getRemoteAddr(), NEW_CARTS);
        var bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static void setCookie(HttpServletResponse response, String value, Duration maxAge) {
        var cookie = ResponseCookie.from(COOKIE, value).httpOnly(true).secure(true).sameSite("Strict")
                .path("/api/v1/cart").maxAge(maxAge).build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
