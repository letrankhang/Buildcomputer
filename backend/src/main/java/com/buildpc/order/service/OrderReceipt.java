package com.buildpc.order.service;

import java.util.stream.Stream;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

import com.buildpc.setting.dto.ShopInfo;
import com.buildpc.setting.service.StoreSettingService;
import com.buildpc.order.dto.OrderResponse;
import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
@RequiredArgsConstructor
public class OrderReceipt {

    private static final String FONT = "Be Vietnam Pro";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy")
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final OrderProcessing orders;
    private final StoreSettingService settings;

    public byte[] pdf(String code) {
        try (var out = new ByteArrayOutputStream()) {
            new PdfRendererBuilder()
                    .useFont(() -> font("Regular"), FONT, 400, BaseRendererBuilder.FontStyle.NORMAL, true)
                    .useFont(() -> font("SemiBold"), FONT, 600, BaseRendererBuilder.FontStyle.NORMAL, true)
                    .withHtmlContent(html(settings.info(), orders.get(code).order()), null)
                    .toStream(out)
                    .run();
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static InputStream font(String weight) {
        try {
            return new ClassPathResource("fonts/BeVietnamPro-" + weight + ".ttf").getInputStream();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String html(ShopInfo shop, OrderResponse order) {
        var to = order.shipTo();
        var contact = Stream.of(shop.address(), shop.hotline(), shop.email()).filter(value -> !value.isBlank())
                .map(OrderReceipt::text).collect(Collectors.joining(", "));
        var lines = order.lines().stream().map(line -> """
                <tr><td>%s<br/><small>%s, bảo hành %d tháng</small></td><td class="n">%d</td>
                <td class="n">%s</td><td class="n">%s</td></tr>
                """.formatted(text(line.name()), text(line.sku()), line.warrantyMonths(), line.quantity(),
                MoneyText.of(line.unitPrice()), MoneyText.of(line.unitPrice() * line.quantity())))
                .collect(Collectors.joining());
        var discounts = order.discounts().stream().map(discount -> """
                <tr><td colspan="3" class="n">%s</td><td class="n">-%s</td></tr>
                """.formatted(text(discount.name()), MoneyText.of(discount.amount()))).collect(Collectors.joining());
        var assembly = order.assemblyFee() == 0 ? "" : """
                <tr><td colspan="3" class="n">Phí lắp ráp</td><td class="n">%s</td></tr>
                """.formatted(MoneyText.of(order.assemblyFee()));
        return """
                <html><head><style>
                @page { size: A4; margin: 18mm; }
                body { font-family: '%s'; font-size: 10pt; }
                h1 { font-size: 16pt; font-weight: 600; } th { text-align: left; font-weight: 600; }
                table { width: 100%%; border-collapse: collapse; -fs-table-paginate: paginate; }
                th, td { padding: 2mm 1mm; border-bottom: 0.2mm solid #999; } tr { page-break-inside: avoid; }
                b { font-weight: 600; } td, p { word-wrap: break-word; } .n { text-align: right; white-space: nowrap; }
                .t { font-weight: 600; }
                </style></head><body>
                <p><b>%s</b><br/>%s</p>
                <h1>Phiếu bán hàng %s</h1>
                <p>Ngày đặt: %s</p>
                <p>Người nhận: %s, %s<br/>Địa chỉ: %s, %s, %s</p>
                <table><thead><tr><th>Sản phẩm</th><th class="n">Số lượng</th><th class="n">Đơn giá</th>
                <th class="n">Thành tiền</th></tr></thead><tbody>%s%s
                <tr><td colspan="3" class="n">Phí giao hàng</td><td class="n">%s</td></tr>
                %s<tr class="t"><td colspan="3" class="n">Tổng cộng</td><td class="n">%s</td></tr></tbody></table>
                <p>Phiếu này không thay cho hóa đơn điện tử.</p>
                </body></html>
                """.formatted(FONT, text(shop.name()), contact, order.code(), DAY.format(order.createdAt()), text(to.recipient()),
                text(to.phone()), text(to.street()), text(to.ward()), text(to.province().label()), lines, discounts,
                MoneyText.of(order.shippingFee()), assembly, MoneyText.of(order.total()));
    }

    private static String text(String value) {
        return HtmlUtils.htmlEscape(value, "UTF-8");
    }
}
