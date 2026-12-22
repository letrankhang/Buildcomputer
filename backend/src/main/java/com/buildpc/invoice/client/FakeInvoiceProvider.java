package com.buildpc.invoice.client;

import java.net.URI;
import java.time.Clock;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.buildpc.common.pdf.PdfRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

@Component
@ConditionalOnProperty("invoices.fake")
public class FakeInvoiceProvider implements InvoiceProvider {

    public static final String REJECTED_TAX_CODE = "0000000000";

    private record Kept(IssuedInvoice invoice, InvoiceData data) {
    }

    private final Map<UUID, Kept> invoices = new ConcurrentHashMap<>();
    private final Clock clock;

    FakeInvoiceProvider(Clock clock, Environment environment, @Value("${orders.site-url}") String siteUrl) {
        if (environment.acceptsProfiles(Profiles.of("prod")) || !"localhost".equals(URI.create(siteUrl).getHost())) {
            throw new IllegalStateException("The fake provider makes invoices without legal value. "
                    + "FIX: set INVOICE_FAKE=false on every site that is not on localhost");
        }
        this.clock = clock;
    }

    @Override
    public Optional<IssuedInvoice> find(UUID key) {
        return Optional.ofNullable(invoices.get(key)).map(Kept::invoice);
    }

    @Override
    public IssuedInvoice issue(InvoiceData data) {
        if (REJECTED_TAX_CODE.equals(data.buyer().taxCode())) {
            throw new InvoiceRejectedException("Mã số thuế người mua không tồn tại");
        }
        var number = "THU-" + data.key().toString().substring(0, 13).toUpperCase(Locale.ROOT);
        return invoices.computeIfAbsent(data.key(), key ->
                new Kept(new IssuedInvoice(number, clock.instant()), data)).invoice();
    }

    @Override
    public byte[] pdf(String number) {
        var data = invoices.values().stream().filter(kept -> kept.invoice().number().equals(number)).findFirst()
                .orElseThrow(() -> new InvoiceRejectedException("Không tìm thấy hóa đơn " + number)).data();
        return PdfRenderer.render("""
                <html><body style="font-family: '%s'"><h1>Hóa đơn thử nghiệm %s</h1>
                <p>Không có giá trị pháp lý.</p><p>Người mua: %s</p><p>Đơn hàng %s, tổng cộng %dđ</p></body></html>
                """.formatted(PdfRenderer.FONT, number, HtmlUtils.htmlEscape(data.buyer().name(), "UTF-8"),
                data.orderCode(), data.total()));
    }
}
