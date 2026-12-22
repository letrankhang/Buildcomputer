package com.buildpc.order.service;

import java.time.Clock;

import com.buildpc.assembly.service.AssemblyService;
import com.buildpc.common.outbox.OutboxService;
import com.buildpc.inventory.service.StockDocumentService;
import com.buildpc.inventory.service.StockService;
import com.buildpc.order.dto.OrderStatus;
import com.buildpc.order.dto.PaymentStatus;
import com.buildpc.order.entity.Order;
import com.buildpc.order.entity.OrderItem;
import com.buildpc.order.entity.Refund;
import com.buildpc.order.repository.RefundRepository;
import com.buildpc.order.repository.ShipmentRepository;
import com.buildpc.promotion.service.DiscountService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class OrderWorkflow {

    static final String CHANGED = "order.changed";

    record OrderChanged(String code, OrderStatus status) {
    }

    private final StockService stocks;
    private final StockDocumentService documents;
    private final AssemblyService assembly;
    private final DiscountService discounts;
    private final ShipmentRepository shipments;
    private final RefundRepository refunds;
    private final OutboxService outbox;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    void move(Order order, OrderStatus next, String by, String note) {
        if (!order.getStatus().canMoveTo(next)) {
            throw OrderException.wrongStatus();
        }
        order.moveTo(next, by, note, clock.instant());
        if (next == OrderStatus.COMPLETED || next == OrderStatus.CANCELLED) {
            stocks.close(order.getCode());
        }
        if (next == OrderStatus.COMPLETED) {
            var goods = shipments.findFirstByOrderIdOrderByIdDesc(order.getId()).orElseThrow().getDocumentId();
            events.publishEvent(new OrderCompleted(order.getCode(), order.getUserId(), order.getShipTo().phone(), goods,
                    order.getCompletedAt(), order.getTotal(), order.getItems().stream().map(OrderItem::toLine).toList()));
        }
        outbox.publish(CHANGED, new OrderChanged(order.getCode(), next));
    }

    void cancel(Order order, String by, String reason) {
        var sent = order.getStatus() == OrderStatus.DELIVERY_FAILED;
        if (sent && shipments.findFirstByOrderIdOrderByIdDesc(order.getId()).orElseThrow()
                .getReturnDocumentId() == null) {
            throw OrderException.conflict("GOODS_NOT_BACK", "Kho cần nhận lại hàng trước khi hủy đơn");
        }
        move(order, OrderStatus.CANCELLED, by, reason);
        discounts.giveBack(order.getCode());
        var issued = assembly.cancel(order.getCode());
        if (!sent) {
            issued.ifPresentOrElse(document -> documents.takeBack(by, order.getCode(), document),
                    () -> stocks.release(order.getCode()));
        }
        order.setCancelRequest(null);
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            requestRefund(order, order.getTotal() - (issued.isPresent() ? order.getAssemblyFee() : 0));
        }
    }

    void requestRefund(Order order, long amount) {
        refunds.save(new Refund(order.getId(), amount, clock.instant()));
    }
}
