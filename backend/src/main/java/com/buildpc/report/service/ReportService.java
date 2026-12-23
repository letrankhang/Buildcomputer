package com.buildpc.report.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.function.ToLongFunction;

import com.buildpc.chat.service.ChatService;
import com.buildpc.contact.service.ContactService;
import com.buildpc.inventory.service.StockService;
import com.buildpc.invoice.service.EInvoiceService;
import com.buildpc.order.dto.RevenuePeriod;
import com.buildpc.order.dto.RevenuePoint;
import com.buildpc.order.service.OrderStatistics;
import com.buildpc.report.dto.Dashboard;
import com.buildpc.report.dto.RevenueReport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ReportService {

    private static final ZoneId SHOP = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int LATEST = 5;

    private final OrderStatistics orders;
    private final StockService stocks;
    private final EInvoiceService invoices;
    private final ContactService contacts;
    private final ChatService chats;
    private final Clock clock;

    public Dashboard dashboard() {
        var today = LocalDate.now(clock.withZone(SHOP));
        var month = orders.revenue(today.withDayOfMonth(1), today, RevenuePeriod.DAY);
        return new Dashboard(month.getLast().revenue(), total(month, RevenuePoint::revenue), orders.placedOn(today),
                orders.queues(), stocks.search("", true, null, 0, 1).total(), invoices.failed(), contacts.waiting(),
                chats.waiting(),
                orders.latest(LATEST));
    }

    public RevenueReport revenue(LocalDate from, LocalDate to, RevenuePeriod period) {
        ReportPeriod.check(from, to);
        var points = orders.revenue(from, to, period);
        return new RevenueReport(total(points, RevenuePoint::revenue), total(points, RevenuePoint::orders), points);
    }

    private static long total(List<RevenuePoint> points, ToLongFunction<RevenuePoint> value) {
        return points.stream().mapToLong(value).sum();
    }
}
