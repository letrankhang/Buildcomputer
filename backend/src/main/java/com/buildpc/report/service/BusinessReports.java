package com.buildpc.report.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.common.pdf.PdfRenderer;
import com.buildpc.inventory.dto.StockAge;
import com.buildpc.inventory.service.StockService;
import com.buildpc.order.dto.RevenuePeriod;
import com.buildpc.order.service.OrderStatistics;
import com.buildpc.product.service.VariantCatalog;
import com.buildpc.report.dto.BusinessReport;
import com.buildpc.report.dto.IdleProduct;
import com.buildpc.report.dto.ProductSales;
import com.buildpc.report.dto.TopCustomer;
import com.buildpc.report.repository.DailySales;
import com.buildpc.report.repository.DailySales.Sold;
import com.buildpc.setting.service.StoreSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BusinessReports {

    private static final int TOP = 20;
    private static final int IDLE = 50;
    private static final Duration IDLE_AFTER = Duration.ofDays(60);
    private static final int MAX_ROWS = 100_000;

    private final OrderStatistics orders;
    private final DailySales sales;
    private final StockService stocks;
    private final VariantCatalog catalog;
    private final ActorDirectory accounts;
    private final StoreSettingService settings;
    private final Clock clock;

    @Transactional(readOnly = true)
    public BusinessReport of(LocalDate from, LocalDate to) {
        ReportPeriod.check(from, to);
        var sold = sales.best(from, to, TOP);
        var idle = stocks.notMovedSince(clock.instant().minus(IDLE_AFTER), IDLE);
        var names = catalog.describe(Stream.concat(sold.stream().map(Sold::variantId),
                idle.stream().map(StockAge::variantId)).collect(Collectors.toSet()));
        return new BusinessReport(from, to, orders.totals(from, to), orders.revenue(from, to, RevenuePeriod.MONTH),
                sold.stream().map(each -> new ProductSales(names.get(each.variantId()).sku(),
                        names.get(each.variantId()).name(), each.quantity(), each.revenue())).toList(),
                idle.stream().map(each -> new IdleProduct(names.get(each.variantId()).sku(),
                        names.get(each.variantId()).name(), each.quantity(), each.lastMoved())).toList(),
                orders.buyers(from, to), orders.topBuyers(from, to, TOP).stream().map(buyer ->
                        new TopCustomer(accounts.name(buyer.userId()), accounts.email(buyer.userId()),
                                buyer.orders(), buyer.spent())).toList());
    }

    @Transactional(readOnly = true)
    public byte[] excel(LocalDate from, LocalDate to) {
        var report = of(from, to);
        if (report.totals().orders() > MAX_ROWS) {
            throw new ReportException("Khoảng này có hơn 100.000 đơn. Hãy chọn khoảng ngắn hơn để tải Excel");
        }
        return ReportWorkbook.write(report, row -> orders.eachCompleted(from, to, row));
    }

    @Transactional(readOnly = true)
    public byte[] pdf(LocalDate from, LocalDate to) {
        return PdfRenderer.render(ReportPage.html(settings.info().name(), of(from, to)));
    }
}
