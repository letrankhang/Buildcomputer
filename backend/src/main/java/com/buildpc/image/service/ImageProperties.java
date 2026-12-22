package com.buildpc.image.service;

import java.net.URI;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("image-store")
record ImageProperties(URI endpoint, @DefaultValue("us-east-1") String region, @DefaultValue("images") String bucket,
        @DefaultValue("") String accessKey, @DefaultValue("") String secretKey) {

    @Override
    public String toString() {
        return "ImageProperties[]";
    }
}
