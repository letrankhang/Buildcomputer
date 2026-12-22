package com.buildpc.order.dto;

import java.time.LocalDate;
import java.time.Period;

public enum RevenuePeriod {
    DAY, MONTH, YEAR;

    public LocalDate startOf(LocalDate day) {
        return switch (this) {
            case DAY -> day;
            case MONTH -> day.withDayOfMonth(1);
            case YEAR -> day.withDayOfYear(1);
        };
    }

    public Period length() {
        return switch (this) {
            case DAY -> Period.ofDays(1);
            case MONTH -> Period.ofMonths(1);
            case YEAR -> Period.ofYears(1);
        };
    }
}
