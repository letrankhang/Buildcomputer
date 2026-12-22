package com.buildpc.marketing.controller;

import com.buildpc.common.security.CurrentUserId;
import com.buildpc.marketing.dto.MarketingConsent;
import com.buildpc.marketing.dto.UnsubscribeRequest;
import com.buildpc.marketing.service.ConsentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class MarketingController {

    private final ConsentService consents;

    @GetMapping("/marketing/consent")
    public MarketingConsent consent(@CurrentUserId Long me) {
        return new MarketingConsent(consents.subscribed(me));
    }

    @PutMapping("/marketing/consent")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void choose(@CurrentUserId Long me, @Valid @RequestBody MarketingConsent body) {
        consents.choose(me, body.subscribed());
    }

    @PostMapping("/marketing/unsubscribe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(@Valid @RequestBody UnsubscribeRequest body) {
        consents.unsubscribe(body.token());
    }
}
