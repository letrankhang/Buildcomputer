package com.buildpc.review.controller;

import java.time.Duration;
import java.util.List;

import com.buildpc.common.ratelimit.RateLimiter;
import com.buildpc.common.ratelimit.RateLimiter.Limit;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.common.web.PageResponse;
import com.buildpc.review.dto.ReviewRequest;
import com.buildpc.review.dto.ReviewResponse;
import com.buildpc.review.dto.ReviewableItem;
import com.buildpc.review.service.ReviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ReviewController {

    private static final Limit PER_USER = new Limit(30, Duration.ofHours(1));

    private final ReviewService reviews;
    private final RateLimiter limiter;

    @GetMapping("/products/{slug}/reviews")
    public PageResponse<ReviewResponse> ofProduct(@PathVariable String slug,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return reviews.ofProduct(slug, page, size);
    }

    @GetMapping("/reviews/waiting")
    public List<ReviewableItem> waiting(@CurrentUserId Long me, @RequestParam @Size(max = 16) String order) {
        return reviews.waiting(me, order);
    }

    @PostMapping("/reviews")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void write(@CurrentUserId Long me, @Valid @RequestBody ReviewRequest body) {
        limiter.take("review:" + me, PER_USER);
        reviews.write(me, body);
    }
}
