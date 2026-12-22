package com.buildpc.warranty.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("warranty")
record WarrantyProperties(@DefaultValue("http://localhost") String siteUrl) {
}
