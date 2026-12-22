package com.buildpc.report.controller;

import java.time.LocalDate;

import com.buildpc.order.dto.RevenuePeriod;
import com.buildpc.report.dto.BusinessReport;
import com.buildpc.report.dto.Dashboard;
import com.buildpc.report.dto.RevenueReport;
import com.buildpc.report.service.BusinessReports;
import com.buildpc.report.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAuthority('report:view')")
@RequiredArgsConstructor
public class ReportController {

    private static final String EXCEL = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final ReportService reports;
    private final BusinessReports business;

    @GetMapping("/dashboard")
    public Dashboard dashboard() {
        return reports.dashboard();
    }

    @GetMapping("/reports/revenue")
    public RevenueReport revenue(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "DAY") RevenuePeriod period) {
        return reports.revenue(from, to, period);
    }

    @GetMapping("/reports/business")
    public BusinessReport business(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return business.of(from, to);
    }

    @GetMapping(value = "/reports/business.xlsx", produces = EXCEL)
    public byte[] excel(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return business.excel(from, to);
    }

    @GetMapping(value = "/reports/business.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public byte[] pdf(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return business.pdf(from, to);
    }
}
