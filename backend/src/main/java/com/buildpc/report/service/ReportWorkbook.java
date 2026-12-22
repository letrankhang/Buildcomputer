package com.buildpc.report.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.function.Consumer;

import com.buildpc.order.dto.CompletedOrder;
import com.buildpc.report.dto.BusinessReport;
import org.apache.commons.compress.archivers.zip.Zip64Mode;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;

final class ReportWorkbook {

    private static final int ROWS_IN_MEMORY = 100;
    private static final int WIDTH = 20 * 256;

    private final SXSSFWorkbook book = new SXSSFWorkbook(ROWS_IN_MEMORY);
    private final CellStyle bold = book.createCellStyle();
    private final CellStyle number = book.createCellStyle();
    private final CellStyle date = book.createCellStyle();

    private ReportWorkbook() {
        var font = book.createFont();
        font.setBold(true);
        bold.setFont(font);
        number.setDataFormat(book.createDataFormat().getFormat("#,##0"));
        date.setDataFormat(book.createDataFormat().getFormat("dd/mm/yyyy hh:mm"));
    }

    static byte[] write(BusinessReport report, Consumer<Consumer<CompletedOrder>> orders) {
        var file = new ReportWorkbook();
        try (var out = new ByteArrayOutputStream(); var book = file.book) {
            // Why: many programs cannot read the large zip format that POI uses by default.
            book.setZip64Mode(Zip64Mode.AsNeeded);
            file.fill(report, orders);
            book.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void fill(BusinessReport report, Consumer<Consumer<CompletedOrder>> orders) {
        var summary = sheet("Tổng hợp", "Chỉ tiêu", "Giá trị");
        ReportPage.summary(report).forEach((name, value) -> add(summary, name, value));
        var months = sheet("Theo tháng", "Tháng", "Số đơn", "Doanh thu");
        report.months().forEach(point -> add(months, ReportPage.month(point.from()), point.orders(), point.revenue()));
        var products = sheet("Bán chạy", "SKU", "Sản phẩm", "Số lượng", "Doanh thu");
        report.bestSellers().forEach(each -> add(products, each.sku(), each.name(), each.quantity(), each.revenue()));
        var idle = sheet("Tồn lâu", "SKU", "Sản phẩm", "Số lượng", "Nhập xuất gần nhất");
        report.idle().forEach(each -> add(idle, each.sku(), each.name(), each.quantity(), each.lastMoved()));
        var customers = sheet("Khách mua nhiều", "Họ tên", "Email", "Số đơn", "Tiền hàng");
        report.topCustomers().forEach(each -> add(customers, each.name(), each.email(), each.orders(), each.spent()));
        var all = sheet("Đơn hoàn thành", "Mã đơn", "Hoàn thành lúc", "Số sản phẩm", "Tiền hàng", "Giảm giá",
                "Phí giao hàng", "Phí lắp ráp", "Tổng cộng", "Đã hoàn", "Thanh toán");
        orders.accept(order -> add(all, order.code(), order.completedAt(), order.items(), order.goods(),
                order.discount(), order.shippingFee(), order.assemblyFee(), order.total(), order.refunded(),
                order.paymentMethod().name()));
    }

    private SXSSFSheet sheet(String name, String... titles) {
        var sheet = book.createSheet(name);
        var row = sheet.createRow(0);
        for (int column = 0; column < titles.length; column++) {
            sheet.setColumnWidth(column, WIDTH);
            var cell = row.createCell(column);
            cell.setCellValue(titles[column]);
            cell.setCellStyle(bold);
        }
        sheet.createFreezePane(0, 1);
        return sheet;
    }

    private void add(SXSSFSheet sheet, Object... values) {
        var row = sheet.createRow(sheet.getLastRowNum() + 1);
        for (int column = 0; column < values.length; column++) {
            var cell = row.createCell(column);
            switch (values[column]) {
                case Number amount -> {
                    cell.setCellValue(amount.doubleValue());
                    cell.setCellStyle(number);
                }
                case Instant time -> {
                    cell.setCellValue(LocalDateTime.ofInstant(time, SalesLedger.SHOP));
                    cell.setCellStyle(date);
                }
                default -> cell.setCellValue(values[column].toString());
            }
        }
    }
}
