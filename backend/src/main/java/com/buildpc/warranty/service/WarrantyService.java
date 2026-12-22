package com.buildpc.warranty.service;

import java.time.Clock;
import java.util.List;

import com.buildpc.common.outbox.OutboxService;
import com.buildpc.image.service.ImageService;
import com.buildpc.warranty.dto.TicketKind;
import com.buildpc.warranty.dto.WarrantyItem;
import com.buildpc.warranty.dto.WarrantyStatus;
import com.buildpc.warranty.dto.WarrantyTicketRequest;
import com.buildpc.warranty.dto.WarrantyTicketResponse;
import com.buildpc.warranty.dto.WarrantyTicketSummary;
import com.buildpc.warranty.repository.WarrantyItemStore;
import com.buildpc.warranty.repository.WarrantyItemStore.Item;
import com.buildpc.warranty.repository.WarrantyTicketStore;
import com.buildpc.warranty.repository.WarrantyTicketStore.Ticket;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

@Service
@RequiredArgsConstructor
public class WarrantyService {

    static final String CHANGED = "warranty.changed";
    private static final int MAX_PHOTOS = 5;
    private static final int LATEST = 100;

    record TicketChanged(long id, WarrantyStatus status) {
    }

    private final WarrantyItemStore items;
    private final WarrantyTicketStore tickets;
    private final WarrantyTerms terms;
    private final WarrantyViews views;
    private final ImageService images;
    private final OutboxService outbox;
    private final TransactionOperations transactions;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<WarrantyItem> items(long userId, String orderCode) {
        return items.ofOrder(orderCode, userId).stream().map(terms::show).toList();
    }

    @Transactional(readOnly = true)
    public List<WarrantyTicketSummary> mine(long userId) {
        return tickets.ofUser(userId, LATEST);
    }

    @Transactional(readOnly = true)
    public WarrantyTicketResponse get(long userId, long id) {
        return views.full(own(userId, id));
    }

    @Transactional
    public WarrantyTicketResponse open(long userId, WarrantyTicketRequest request) {
        var item = items.lock(request.itemId()).filter(each -> each.userId() == userId)
                .orElseThrow(WarrantyService::missingItem);
        return open(item, request);
    }

    WarrantyTicketResponse open(Item item, WarrantyTicketRequest request) {
        if ((request.kind() == TicketKind.RETURN) != (request.cause() != null)) {
            throw WarrantyException.invalid("CAUSE_REQUIRED", "Đổi trả cần chọn lý do, bảo hành thì không");
        }
        if (request.quantity() > item.quantity()) {
            throw WarrantyException.invalid("QUANTITY_TOO_LARGE", "Bạn chỉ có " + item.quantity() + " sản phẩm này");
        }
        if (request.kind() == TicketKind.WARRANTY && !terms.underWarranty(item)) {
            throw WarrantyException.conflict("WARRANTY_OVER", "Sản phẩm này không còn trong thời hạn bảo hành");
        }
        if (request.kind() == TicketKind.RETURN && !terms.returnable(item)) {
            throw WarrantyException.conflict("RETURN_OVER", "Sản phẩm này đã quá hạn đổi trả "
                    + WarrantyTerms.RETURN_DAYS + " ngày từ ngày nhận hàng");
        }
        var id = tickets.open(request, clock.instant()).orElseThrow(() -> WarrantyException.conflict("TICKET_OPEN",
                "Sản phẩm này đang có một phiếu chưa xử lý xong"));
        outbox.publish(CHANGED, new TicketChanged(id, WarrantyStatus.RECEIVED));
        return views.full(tickets.find(id).orElseThrow());
    }

    public WarrantyTicketResponse addPhoto(long userId, long id, byte[] file) {
        requireRoom(own(userId, id));
        var key = images.save(file);
        try {
            return transactions.execute(status -> {
                var ticket = tickets.lock(id).orElseThrow();
                requireRoom(ticket);
                tickets.addPhoto(id, key);
                return views.full(ticket);
            });
        } catch (RuntimeException e) {
            images.delete(List.of(key));
            throw e;
        }
    }

    static WarrantyException missingItem() {
        return WarrantyException.notFound("sản phẩm đã mua này");
    }

    static WarrantyException missingTicket() {
        return WarrantyException.notFound("phiếu này");
    }

    private void requireRoom(Ticket ticket) {
        if (!ticket.status().open()) {
            throw WarrantyException.wrongStatus();
        }
        if (tickets.photos(ticket.id()).size() >= MAX_PHOTOS) {
            throw WarrantyException.conflict("TOO_MANY_PHOTOS", "Mỗi phiếu có tối đa " + MAX_PHOTOS + " ảnh");
        }
    }

    private Ticket own(long userId, long id) {
        return tickets.find(id).filter(ticket -> items.find(ticket.itemId()).orElseThrow().userId() == userId)
                .orElseThrow(WarrantyService::missingTicket);
    }
}
