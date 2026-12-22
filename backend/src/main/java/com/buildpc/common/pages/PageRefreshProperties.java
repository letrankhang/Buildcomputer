package com.buildpc.common.pages;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("pages")
record PageRefreshProperties(@DefaultValue("") String webUrl, @DefaultValue("") String secret) {

    @Override
    public String toString() {
        return "PageRefreshProperties[]";
    }
}
