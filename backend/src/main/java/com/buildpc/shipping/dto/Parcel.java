package com.buildpc.shipping.dto;

public record Parcel(String key, String recipient, String phone, String address, long collect) {
}
