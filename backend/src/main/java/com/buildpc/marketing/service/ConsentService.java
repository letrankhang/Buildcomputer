package com.buildpc.marketing.service;

import java.time.Clock;
import java.util.UUID;

import com.buildpc.marketing.repository.ConsentStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConsentService {

    private final ConsentStore consents;
    private final Clock clock;

    @Transactional(readOnly = true)
    public boolean subscribed(long userId) {
        return consents.granted(userId);
    }

    @Transactional
    public void choose(long userId, boolean subscribed) {
        if (subscribed) {
            consents.grant(userId, clock.instant());
        } else {
            consents.withdraw(userId, clock.instant());
        }
    }

    @Transactional
    public void unsubscribe(UUID token) {
        if (!consents.withdraw(token, clock.instant())) {
            throw MarketingException.notFound("đăng ký nhận email này");
        }
    }
}
