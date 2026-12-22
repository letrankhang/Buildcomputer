package com.buildpc.marketing.controller;

import java.time.Duration;

import com.buildpc.common.ratelimit.RateLimiter;
import com.buildpc.common.ratelimit.RateLimiter.Limit;
import com.buildpc.common.security.Actor;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.marketing.dto.CampaignList;
import com.buildpc.marketing.dto.CampaignRequest;
import com.buildpc.marketing.service.CampaignService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/campaigns")
@PreAuthorize("hasAuthority('campaign:send')")
public class CampaignController {

    private static final Limit TESTS = new Limit(10, Duration.ofHours(1));

    private final CampaignService campaigns;
    private final RateLimiter limiter;

    @GetMapping
    public CampaignList all(@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return campaigns.all(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void add(@Valid @RequestBody CampaignRequest body) {
        campaigns.add(body);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable long id, @Valid @RequestBody CampaignRequest body) {
        campaigns.update(id, body);
    }

    @PostMapping("/{id}/test")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void test(@CurrentUserId Long me, @PathVariable long id) {
        limiter.take("campaign-test:" + me, TESTS);
        campaigns.test(me, id);
    }

    @PostMapping("/{id}/send")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void start(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id) {
        campaigns.start(new Actor(me, http.getRemoteAddr()), id);
    }

    @PostMapping("/{id}/stop")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void stop(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id) {
        campaigns.stop(new Actor(me, http.getRemoteAddr()), id);
    }
}
