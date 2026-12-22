package com.buildpc.report.service;

import java.time.LocalDate;

final class ReportPeriod {

    private static final int MAX_YEARS = 5;

    private ReportPeriod() {
    }

    static void check(LocalDate from, LocalDate to) {
        if (to.isBefore(from) || from.plusYears(MAX_YEARS).isBefore(to)) {
            throw new ReportException("Chọn ngày kết thúc sau ngày bắt đầu, trong vòng " + MAX_YEARS + " năm");
        }
    }
}
