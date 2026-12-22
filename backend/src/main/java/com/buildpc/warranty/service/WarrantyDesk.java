package com.buildpc.warranty.service;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.audit.service.AuditService;
import com.buildpc.audit.service.AuditTarget;
import com.buildpc.common.outbox.OutboxService;
import com.buildpc.common.security.Actor;
import com.buildpc.common.web.PageResponse;
import com.buildpc.inventory.dto.ReturnedGoods;
import com.buildpc.inventory.service.StockDocumentService;
import com.buildpc.order.service.OrderRefunds;
import com.buildpc.warranty.dto.AdminWarrantyTicket;
import com.buildpc.warranty.dto.ExchangeRequest;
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

@Service
@RequiredArgsConstructor
public class WarrantyDesk {

    private static final int FOUND = 50;

    private final WarrantyItemStore items;
    private final WarrantyTicketStore tickets;
    private final WarrantyService customers;
    private final WarrantyTerms terms;
    private final WarrantyViews views;
    private final StockDocumentService documents;
    private final OrderRefunds refunds;
    private final ActorDirectory accounts;
    private final AuditService audit;
    private final OutboxService outbox;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<WarrantyItem> items(String text) {
        return text.isBlank() ? List.of() : items.search(text.strip(), FOUND).stream().map(terms::show).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<WarrantyTicketSummary> search(String text, WarrantyStatus status, int page, int size) {
        var wanted = status == null ? "" : status.name();
        return new PageResponse<>(tickets.search(text.strip(), wanted, page, size), page, size,
                tickets.count(text.strip(), wanted));
    }

    @Transactional(readOnly = true)
    public AdminWarrantyTicket get(long id) {
        var ticket = tickets.find(id).orElseThrow(WarrantyService::missingTicket);
        var item = items.find(ticket.itemId()).orElseThrow();
        return new AdminWarrantyTicket(views.full(ticket), accounts.email(item.userId()), item.phone(),
                ticket.goodsBack(), item.unitPaid() == null ? null : item.unitPaid() * ticket.quantity(),
                tickets.logs(id), tickets.earlier(ticket));
    }

    @Transactional
    public WarrantyTicketResponse open(Actor actor, WarrantyTicketRequest request) {
        var item = items.lock(request.itemId()).orElseThrow(WarrantyService::missingItem);
        var opened = customers.open(item, request);
        audit.record(actor, "WARRANTY_CHANGED", target(opened.summary().id(), opened.summary().kind()), null,
                facts(WarrantyStatus.RECEIVED, ""));
        return opened;
    }

    @Transactional
    public void accept(Actor actor, long id) {
        move(actor, lock(id, WarrantyStatus.RECEIVED), WarrantyStatus.PROCESSING, "");
    }

    @Transactional
    public void reject(Actor actor, long id, String reason) {
        var ticket = tickets.lock(id).filter(each -> each.status().open()).orElseThrow(WarrantyException::wrongStatus);
        if (ticket.goodsBack()) {
            throw WarrantyException.conflict("GOODS_BACK", "Kho đã nhận lại hàng nên không từ chối được. Hãy hoàn tiền");
        }
        move(actor, ticket, WarrantyStatus.REJECTED, reason.strip());
    }

    @Transactional
    public void log(Actor actor, long id, String note) {
        lock(id, WarrantyStatus.PROCESSING);
        tickets.addLog(id, note.strip(), accounts.email(actor.userId()), clock.instant());
    }

    @Transactional
    public void repaired(Actor actor, long id, String result) {
        var ticket = lock(id, WarrantyStatus.PROCESSING);
        if (ticket.kind() != TicketKind.WARRANTY) {
            throw WarrantyException.wrongStatus();
        }
        move(actor, ticket, WarrantyStatus.DONE, result.strip());
    }

    @Transactional
    public void exchange(Actor actor, long id, ExchangeRequest request) {
        var ticket = lock(id, WarrantyStatus.PROCESSING);
        if (ticket.goodsBack()) {
            throw WarrantyException.wrongStatus();
        }
        var item = items.lock(ticket.itemId()).orElseThrow();
        documents.exchange(accounts.email(actor.userId()), item.orderCode(), item.documentId(),
                goods(item, ticket, request.resellable()), request.newSerial());
        if (request.newSerial() != null) {
            items.replace(item, request.newSerial());
        }
        move(actor, ticket, WarrantyStatus.DONE, request.newSerial() == null ? "Đã đổi sản phẩm mới"
                : "Đã đổi sản phẩm mới, serial " + request.newSerial().toUpperCase(Locale.ROOT));
    }

    @Transactional
    public void takeBack(Actor actor, long id, boolean resellable) {
        var ticket = lock(id, WarrantyStatus.PROCESSING);
        if (ticket.kind() != TicketKind.RETURN || ticket.goodsBack()) {
            throw WarrantyException.wrongStatus();
        }
        var item = items.lock(ticket.itemId()).orElseThrow();
        documents.returnGoods(accounts.email(actor.userId()), item.orderCode(), item.documentId(),
                goods(item, ticket, resellable));
        items.take(item, ticket.quantity());
        tickets.goodsBack(id);
    }

    @Transactional
    public void refund(Actor actor, long id, long amount) {
        var ticket = lock(id, WarrantyStatus.PROCESSING);
        if (!ticket.goodsBack()) {
            throw WarrantyException.conflict("GOODS_NOT_BACK", "Kho cần nhận lại hàng trước khi hoàn tiền");
        }
        var item = items.find(ticket.itemId()).orElseThrow();
        if (item.unitPaid() != null && amount > item.unitPaid() * ticket.quantity()) {
            throw WarrantyException.invalid("REFUND_TOO_LARGE", "Số tiền hoàn lớn hơn số khách đã trả cho sản phẩm này");
        }
        refunds.request(item.orderCode(), amount);
        move(actor, ticket, WarrantyStatus.DONE, "Hoàn tiền " + String.format(Locale.ROOT, "%,dđ", amount).replace(',', '.'));
    }

    private Ticket lock(long id, WarrantyStatus expected) {
        var ticket = tickets.lock(id).orElseThrow(WarrantyService::missingTicket);
        if (ticket.status() != expected) {
            throw WarrantyException.wrongStatus();
        }
        return ticket;
    }

    private void move(Actor actor, Ticket ticket, WarrantyStatus next, String result) {
        tickets.move(ticket.id(), next, result);
        audit.record(actor, "WARRANTY_CHANGED", target(ticket.id(), ticket.kind()), facts(ticket.status(), ""),
                facts(next, result));
        outbox.publish(WarrantyService.CHANGED, new WarrantyService.TicketChanged(ticket.id(), next));
    }

    private static ReturnedGoods goods(Item item, Ticket ticket, boolean resellable) {
        return new ReturnedGoods(item.variantId(), ticket.quantity(), item.serial(), resellable);
    }

    private static Map<String, Object> facts(WarrantyStatus status, String result) {
        return result.isEmpty() ? Map.of("status", status) : Map.of("status", status, "result", result);
    }

    private static AuditTarget target(long id, TicketKind kind) {
        return new AuditTarget("WARRANTY", id, kind.code(id));
    }
}
