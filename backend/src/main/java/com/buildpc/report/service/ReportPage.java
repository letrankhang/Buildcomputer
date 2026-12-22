package com.buildpc.report.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.buildpc.common.pdf.PdfRenderer;
import com.buildpc.report.dto.BusinessReport;
import org.springframework.web.util.HtmlUtils;

final class ReportPage {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM/yyyy");

    private ReportPage() {
    }

    static Map<String, Object> summary(BusinessReport report) {
        var totals = report.totals();
        var rows = new LinkedHashMap<String, Object>();
        rows.put("Từ ngày", DAY.format(report.from()));
        rows.put("Đến ngày", DAY.format(report.to()));
        rows.put("Đơn hoàn thành", totals.orders());
        rows.put("Tiền hàng", totals.goods());
        rows.put("Giảm giá", totals.discounts());
        rows.put("Đã hoàn tiền", totals.refunds());
        rows.put("Doanh thu tiền hàng", report.revenue());
        rows.put("Phí giao hàng đã thu", totals.shippingFees());
        rows.put("Phí lắp ráp đã thu", totals.assemblyFees());
        rows.put("Khách mua lần đầu", report.buyers().firstTime());
        rows.put("Khách mua lại", report.buyers().returning());
        return rows;
    }

    static String month(LocalDate day) {
        return MONTH.format(day);
    }

    static String html(String shop, BusinessReport report) {
        var body = new StringBuilder();
        table(body, "Tổng hợp", List.of("Chỉ tiêu", "Giá trị"), summary(report).entrySet().stream()
                .map(row -> List.of(row.getKey(), row.getValue())));
        table(body, "Theo tháng", List.of("Tháng", "Số đơn", "Doanh thu"), report.months().stream()
                .map(point -> List.of(month(point.from()), point.orders(), point.revenue())));
        table(body, "Bán chạy", List.of("SKU", "Sản phẩm", "Số lượng", "Doanh thu"), report.bestSellers().stream()
                .map(each -> List.of(each.sku(), each.name(), each.quantity(), each.revenue())));
        table(body, "Tồn lâu", List.of("SKU", "Sản phẩm", "Số lượng", "Nhập xuất gần nhất"), report.idle().stream()
                .map(each -> List.of(each.sku(), each.name(), each.quantity(),
                        DAY.format(each.lastMoved().atZone(SalesLedger.SHOP)))));
        table(body, "Khách mua nhiều", List.of("Họ tên", "Email", "Số đơn", "Tiền hàng"),
                report.topCustomers().stream()
                        .map(each -> List.of(each.name(), each.email(), each.orders(), each.spent())));
        return """
                <html><head><style>
                @page { size: A4; margin: 16mm; }
                body { font-family: '%s'; font-size: 9pt; }
                h1 { font-size: 16pt; font-weight: 600; } h2 { font-size: 12pt; font-weight: 600; margin-top: 8mm; }
                table { width: 100%%; border-collapse: collapse; -fs-table-paginate: paginate; }
                th, td { padding: 1.5mm 1mm; border-bottom: 0.2mm solid #999; text-align: left; word-wrap: break-word; }
                th { font-weight: 600; } tr { page-break-inside: avoid; } .n { text-align: right; }
                </style></head><body><h1>Báo cáo kinh doanh, %s</h1>%s</body></html>
                """.formatted(PdfRenderer.FONT, text(shop), body);
    }

    private static void table(StringBuilder out, String title, List<String> heads, Stream<List<Object>> rows) {
        out.append("<h2>").append(title).append("</h2><table><thead><tr>");
        heads.forEach(head -> out.append("<th>").append(head).append("</th>"));
        out.append("</tr></thead><tbody>");
        rows.forEach(row -> {
            out.append("<tr>");
            row.forEach(value -> out.append(value instanceof Number ? "<td class=\"n\">" : "<td>")
                    .append(value instanceof Number ? "%,d".formatted(value).replace(',', '.') : text((String) value))
                    .append("</td>"));
            out.append("</tr>");
        });
        out.append("</tbody></table>");
    }

    private static String text(String value) {
        return HtmlUtils.htmlEscape(value, "UTF-8");
    }
}
