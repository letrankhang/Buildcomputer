package com.buildpc.order.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("orders")
record OrderProperties(@DefaultValue("http://localhost") String siteUrl) {
}
