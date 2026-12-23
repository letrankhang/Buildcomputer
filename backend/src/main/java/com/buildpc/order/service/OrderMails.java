package com.buildpc.order.service;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.order.dto.OrderStatus;
import com.buildpc.order.dto.OrderStep;
import com.buildpc.order.dto.PaymentMethod;
import com.buildpc.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class OrderMails {

    record Mail(String recipient, String subject, String text) {
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm 'ngày' dd/MM/yyyy")
            .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final OrderRepository orders;
    private final OrderViews views;
    private final ActorDirectory accounts;
    private final OrderProperties properties;

    @Transactional(readOnly = true)
    Mail placed(String code) {
        var order = orders.findByCode(code).orElseThrow();
        var view = views.full(order);
        var lines = view.lines().stream().map(line -> "- " + line.name() + " x " + line.quantity() + ": "
                + MoneyText.of(line.unitPrice() * line.quantity())).collect(Collectors.joining("\n"));
        var transfer = view.transfer();
        var payment = order.getPaymentMethod() == PaymentMethod.COD ? "Bạn trả tiền khi nhận hàng."
                : view.payBefore() != null ? "Vui lòng thanh toán trước %s, nếu không đơn sẽ tự hủy: %s/thanh-toan"
                        .formatted(TIME.format(view.payBefore()), link(code))
                : order.getPaymentMethod() == PaymentMethod.ONLINE ? "Trạng thái thanh toán có trong trang đơn hàng."
                : transfer == null ? "Trạng thái chuyển khoản có trong trang đơn hàng." : """
                Vui lòng chuyển khoản trước %s, nếu không đơn sẽ tự hủy.
                Ngân hàng: %s
                Số tài khoản: %s
                Chủ tài khoản: %s
                Số tiền: %s
                Nội dung: %s""".formatted(TIME.format(transfer.deadline()), transfer.bank(), transfer.account(),
                transfer.owner(), MoneyText.of(transfer.amount()), transfer.content());
        var discounts = view.discounts().stream().map(discount -> "\n" + discount.name() + ": -"
                + MoneyText.of(discount.amount())).collect(Collectors.joining());
        var assembly = view.assemblyFee() == 0 ? "" : "\nPhí lắp ráp: " + MoneyText.of(view.assemblyFee());
        return new Mail(accounts.email(order.getUserId()), "Đã nhận đơn hàng " + code, """
                Cửa hàng đã nhận đơn %s.

                %s%s

                Phí giao hàng: %s%s
                Tổng cộng: %s

                %s

                Xem đơn hàng: %s
                """.formatted(code, lines, discounts, MoneyText.of(view.shippingFee()), assembly, MoneyText.of(view.total()), payment,
                link(code)));
    }

    @Transactional(readOnly = true)
    Mail changed(String code, OrderStatus status) {
        var order = orders.findByCode(code).orElseThrow();
        var view = views.full(order);
        var reason = view.history().stream().filter(step -> step.status() == status)
                .reduce((first, last) -> last).map(OrderStep::note).orElse("");
        var news = switch (status) {
            case PENDING, PROCESSING -> "Cửa hàng đã xác nhận đơn và đang chuẩn bị hàng.";
            case SHIPPING -> "Đơn đang được giao. Đơn vị vận chuyển: %s, %s.".formatted(view.shipment().carrier(),
                    view.shipment().trackingCode() == null ? "mã vận đơn sẽ có trong trang đơn hàng"
                            : "mã vận đơn: " + view.shipment().trackingCode());
            case DELIVERY_FAILED -> "Đơn giao chưa thành công. Lý do: " + reason + ". Cửa hàng sẽ liên hệ với bạn.";
            case COMPLETED -> "Đơn đã hoàn thành. Cảm ơn bạn đã mua hàng.";
            case CANCELLED -> "Đơn đã hủy. Lý do: " + reason
                    + ".\nNếu bạn đã chuyển tiền, cửa hàng sẽ hoàn lại. Hãy liên hệ cửa hàng nếu cần.";
        };
        return new Mail(accounts.email(order.getUserId()), "Đơn hàng " + code + ": " + title(status), """
                %s

                Xem đơn hàng: %s
                """.formatted(news, link(code)));
    }

    private static String title(OrderStatus status) {
        return switch (status) {
            case PENDING -> "chờ xác nhận";
            case PROCESSING -> "đang chuẩn bị";
            case SHIPPING -> "đang giao";
            case DELIVERY_FAILED -> "giao chưa thành công";
            case COMPLETED -> "hoàn thành";
            case CANCELLED -> "đã hủy";
        };
    }

    private String link(String code) {
        return properties.siteUrl() + "/don-hang/" + code;
    }
}
