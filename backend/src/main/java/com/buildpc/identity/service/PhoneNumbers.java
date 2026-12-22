package com.buildpc.identity.service;

final class PhoneNumbers {

    private PhoneNumbers() {
    }

    static String normalize(String phone) {
        return phone == null ? null : phone.replaceAll("[ .-]", "").replaceFirst("^\\+84", "0");
    }
}
