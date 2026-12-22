package com.buildpc.order.service;

import java.text.NumberFormat;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Collectors;

import com.buildpc.audit.service.ActorDirectory;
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
    private final OrderService service;
    private final ActorDirectory accounts;
    private final OrderProperties properties;

    @Transactional(readOnly = true)
    Mail placed(String code) {
        var order = orders.findByCode(code).orElseThrow();
        var view = service.toResponse(order);
        var lines = view.lines().stream().map(line -> "- " + line.name() + " x " + line.quantity() + ": "
                + money(line.unitPrice() * line.quantity())).collect(Collectors.joining("\n"));
        var transfer = view.transfer();
        var payment = order.getPaymentMethod() == PaymentMethod.COD ? "Bạn trả tiền khi nhận hàng."
                : transfer == null ? "Trạng thái chuyển khoản có trong trang đơn hàng." : """
                Vui lòng chuyển khoản trước %s, nếu không đơn sẽ tự hủy.
                Ngân hàng: %s
                Số tài khoản: %s
                Chủ tài khoản: %s
                Số tiền: %s
                Nội dung: %s""".formatted(TIME.format(transfer.deadline()), transfer.bank(), transfer.account(),
                transfer.owner(), money(transfer.amount()), transfer.content());
        return new Mail(accounts.email(order.getUserId()), "Đã nhận đơn hàng " + code, """
                Cửa hàng đã nhận đơn %s.

                %s

                Phí giao hàng: %s
                Tổng cộng: %s

                %s

                Xem đơn hàng: %s
                """.formatted(code, lines, money(view.shippingFee()), money(view.total()), payment, link(code)));
    }

    @Transactional(readOnly = true)
    Mail expired(String code) {
        var order = orders.findByCode(code).orElseThrow();
        return new Mail(accounts.email(order.getUserId()), "Đơn hàng " + code + " đã hủy", """
                Đơn %s đã tự hủy vì cửa hàng chưa nhận được chuyển khoản đúng hạn.

                Nếu bạn đã chuyển tiền, vui lòng liên hệ cửa hàng và báo mã đơn.
                Xem đơn hàng: %s
                """.formatted(code, link(code)));
    }

    private String link(String code) {
        return properties.siteUrl() + "/don-hang/" + code;
    }

    private static String money(long amount) {
        return NumberFormat.getInstance(Locale.of("vi", "VN")).format(amount) + "đ";
    }
}
