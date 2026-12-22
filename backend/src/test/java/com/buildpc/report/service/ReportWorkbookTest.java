package com.buildpc.report.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;
import java.util.zip.ZipInputStream;

import com.buildpc.order.dto.BuyerCounts;
import com.buildpc.order.dto.CompletedOrder;
import com.buildpc.order.dto.PaymentMethod;
import com.buildpc.order.dto.SalesTotals;
import com.buildpc.report.dto.BusinessReport;
import com.buildpc.report.dto.ProductSales;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class ReportWorkbookTest {

    private static final BusinessReport REPORT = new BusinessReport(LocalDate.of(2030, 1, 1), LocalDate.of(2030, 1, 31),
            new SalesTotals(1L, 1_000_000L, 100_000L, 50_000L, 30_000L, 0L), List.of(),
            List.of(new ProductSales("CPU-1", "=1+1", 2L, 900_000L)), List.of(), new BuyerCounts(1L, 0L), List.of());

    @Test
    void numbers_stay_numbers_and_names_never_become_formulas() throws Exception {
        var file = ReportWorkbook.write(REPORT, use -> use.accept(order(1)));
        try (var book = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            var summary = book.getSheet("Tổng hợp");
            assertThat(summary.getRow(7).getCell(0).getStringCellValue()).isEqualTo("Doanh thu tiền hàng");
            assertThat(summary.getRow(7).getCell(1).getNumericCellValue()).isEqualTo(850_000);
            assertThat(book.getSheet("Bán chạy").getRow(1).getCell(1).getCellType()).isEqualTo(CellType.STRING);
            var order = book.getSheet("Đơn hoàn thành").getRow(1);
            assertThat(order.getCell(0).getStringCellValue()).isEqualTo("DH1");
            assertThat(order.getCell(1).getLocalDateTimeCellValue()).isEqualTo("2030-01-01T07:00:00");
        }
    }

    @Test
    void a_file_has_every_one_of_fifty_thousand_orders() throws Exception {
        var file = ReportWorkbook.write(REPORT, use -> {
            for (int number = 1; number <= 50_000; number++) {
                use.accept(order(number));
            }
        });
        var rows = 0;
        try (var archive = new ZipInputStream(new ByteArrayInputStream(file))) {
            for (var entry = archive.getNextEntry(); entry != null; entry = archive.getNextEntry()) {
                if (entry.getName().endsWith("/sheet6.xml")) {
                    var scanner = new Scanner(archive, StandardCharsets.UTF_8).useDelimiter("<row ");
                    for (scanner.next(); scanner.hasNext(); scanner.next()) {
                        rows++;
                    }
                }
            }
        }
        assertThat(rows).isEqualTo(50_001);
    }

    private static CompletedOrder order(int number) {
        return new CompletedOrder("DH" + number, Instant.parse("2030-01-01T00:00:00Z"), 1, 1_000_000, 0, 30_000, 0,
                1_030_000, 0, PaymentMethod.COD);
    }
}
