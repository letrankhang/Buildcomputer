package com.buildpc.marketing.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("marketing")
record MarketingProperties(@DefaultValue("http://localhost") String siteUrl) {
}
