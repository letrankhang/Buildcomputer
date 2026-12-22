package com.buildpc.warranty.service;

import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.warranty.dto.TicketKind;
import com.buildpc.warranty.dto.WarrantyStatus;
import com.buildpc.warranty.repository.WarrantyItemStore;
import com.buildpc.warranty.repository.WarrantyTicketStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class WarrantyMails {

    record WarrantyMail(String recipient, String subject, String text) {
    }

    private final WarrantyTicketStore tickets;
    private final WarrantyItemStore items;
    private final ActorDirectory accounts;
    private final WarrantyProperties properties;

    @Transactional(readOnly = true)
    WarrantyMail changed(long id, WarrantyStatus status) {
        var ticket = tickets.find(id).orElseThrow();
        var item = items.find(ticket.itemId()).orElseThrow();
        var code = ticket.kind().code(id);
        var subject = ticket.kind() == TicketKind.WARRANTY ? "Phiếu bảo hành " : "Phiếu đổi trả ";
        var title = switch (status) {
            case RECEIVED -> "đã tiếp nhận";
            case PROCESSING -> "đang xử lý";
            case DONE -> "hoàn tất";
            case REJECTED -> "từ chối";
        };
        var news = switch (status) {
            case RECEIVED -> "Cửa hàng đã nhận yêu cầu và sẽ liên hệ với bạn.";
            case PROCESSING -> "Cửa hàng đang kiểm tra sản phẩm.";
            case DONE -> "Kết quả: " + ticket.result() + ".";
            case REJECTED -> "Cửa hàng không nhận yêu cầu này. Lý do: " + ticket.result();
        };
        return new WarrantyMail(accounts.email(item.userId()), subject + code + ": " + title, """
                Sản phẩm: %s
                %s
                Xem phiếu: %s/bao-hanh/%d
                """.formatted(item.name(), news, properties.siteUrl(), id));
    }
}
