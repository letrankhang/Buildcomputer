package com.buildpc.invoice.service;

import java.util.List;
import java.util.stream.Stream;

import com.buildpc.invoice.client.InvoiceData;
import com.buildpc.invoice.client.InvoiceData.Buyer;
import com.buildpc.invoice.client.InvoiceData.Line;
import com.buildpc.invoice.client.InvoiceRejectedException;
import com.buildpc.invoice.dto.InvoiceKind;
import com.buildpc.invoice.repository.EInvoiceStore;
import com.buildpc.invoice.repository.EInvoiceStore.Row;
import com.buildpc.order.dto.AdminOrderResponse;
import com.buildpc.order.dto.OrderResponse;
import com.buildpc.order.service.OrderProcessing;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class EInvoiceContent {

    record InvoiceMail(String recipient, String subject, String text) {
    }

    private final EInvoiceStore invoices;
    private final OrderProcessing orders;

    InvoiceData of(Row row) {
        var invoice = row.invoice();
        var order = orders.get(invoice.orderCode());
        if (invoice.kind() == InvoiceKind.ORIGINAL) {
            return new InvoiceData(row.key(), invoice.orderCode(), buyer(order), lines(order.order()),
                    invoice.amount(), null);
        }
        var original = invoices.original(invoice.orderCode()).orElseThrow().invoice().number();
        if (original == null) {
            throw new InvoiceRejectedException("Chờ lập xong hóa đơn gốc rồi mới điều chỉnh được");
        }
        return new InvoiceData(row.key(), invoice.orderCode(), buyer(order),
                List.of(new Line("Hoàn tiền hàng trả lại", 1, invoice.amount())), invoice.amount(), original);
    }

    InvoiceMail mail(long id) {
        var invoice = invoices.find(id).orElseThrow().invoice();
        var name = invoice.kind() == InvoiceKind.ORIGINAL ? "Hóa đơn điện tử" : "Hóa đơn điều chỉnh";
        return new InvoiceMail(buyer(orders.get(invoice.orderCode())).email(),
                name + " của đơn " + invoice.orderCode(), """
                %s số %s đã được lập.
                Bạn có thể tải hóa đơn trong trang đơn hàng %s trên website của cửa hàng.
                """.formatted(name, invoice.number(), invoice.orderCode()));
    }

    private static Buyer buyer(AdminOrderResponse order) {
        var asked = order.order().invoice();
        if (asked != null) {
            return new Buyer(asked.name(), asked.taxCode(), asked.address(), asked.email());
        }
        var to = order.order().shipTo();
        return new Buyer(to.recipient(), null, String.join(", ", to.street(), to.ward(), to.province().label()),
                order.customerEmail());
    }

    private static List<Line> lines(OrderResponse order) {
        var goods = order.lines().stream().map(line -> new Line(line.name(), line.quantity(),
                line.unitPrice() * line.quantity() - line.discount()));
        var fees = Stream.of(new Line("Phí giao hàng", 1, order.shippingFee()),
                new Line("Phí lắp ráp", 1, order.assemblyFee())).filter(line -> line.amount() > 0);
        return Stream.concat(goods, fees).toList();
    }
}
