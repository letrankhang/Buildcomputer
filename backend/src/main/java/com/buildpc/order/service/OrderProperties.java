package com.buildpc.order.service;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("orders")
record OrderProperties(@DefaultValue("http://localhost") String siteUrl, @DefaultValue("24h") Duration transferTime,
        @DefaultValue Bank bank) {

    record Bank(@DefaultValue("") String name, @DefaultValue("") String account, @DefaultValue("") String owner) {

        boolean ready() {
            return !name.isBlank() && !account.isBlank() && !owner.isBlank();
        }
    }
}
