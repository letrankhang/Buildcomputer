package com.buildpc.setting.dto;

import java.time.Duration;

public record BankAccount(String name, String account, String owner, Duration transferTime) {

    public boolean ready() {
        return !account.isBlank();
    }
}
