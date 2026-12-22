package com.buildpc.order.service;

import java.time.Clock;
import java.util.Set;

import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.audit.service.AuditService;
import com.buildpc.audit.service.AuditTarget;
import com.buildpc.common.security.Actor;
import com.buildpc.common.web.PageResponse;
import com.buildpc.inventory.service.StockDocumentService;
import com.buildpc.order.dto.AdminOrderResponse;
import com.buildpc.order.dto.OrderFilter;
import com.buildpc.order.dto.OrderStatus;
import com.buildpc.order.dto.OrderSummary;
import com.buildpc.order.dto.PaymentMethod;
import com.buildpc.order.dto.PaymentStatus;
import com.buildpc.order.dto.ShipRequest;
import com.buildpc.order.entity.Order;
import com.buildpc.order.entity.Payment;
import com.buildpc.order.entity.Shipment;
import com.buildpc.order.repository.OrderRepository;
import com.buildpc.order.repository.PaymentRepository;
import com.buildpc.order.repository.RefundRepository;
import com.buildpc.order.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderProcessing {

    private record Money(long amount, String note) {
    }

    private final OrderRepository orders;
    private final ShipmentRepository shipments;
    private final PaymentRepository payments;
    private final RefundRepository refunds;
    private final StockDocumentService documents;
    private final OrderWorkflow workflow;
    private final OrderViews views;
    private final ActorDirectory accounts;
    private final AuditService audit;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<OrderSummary> search(String text, OrderStatus status, OrderFilter filter, int page, int size) {
        var found = orders.search(text.strip(), text.replaceAll("[ .-]", ""), status == null ? "" : status.name(),
                filter == null ? "" : filter.name(), PageRequest.of(page, size));
        return new PageResponse<>(found.map(views::summary).getContent(), page, size, found.getTotalElements());
    }

    @Transactional(readOnly = true)
    public AdminOrderResponse get(String code) {
        return views.forStaff(orders.findByCode(code).orElseThrow(OrderProcessing::missing));
    }

    @Transactional
    public AdminOrderResponse confirm(long userId, String code) {
        var order = lock(code);
        if (order.getPaymentMethod() != PaymentMethod.COD && order.getPaymentStatus() != PaymentStatus.PAID) {
            throw OrderException.conflict("NOT_PAID", "Đơn trả trước chỉ được xác nhận sau khi đã nhận tiền");
        }
        workflow.move(order, OrderStatus.PROCESSING, accounts.email(userId), "");
        return views.forStaff(order);
    }

    // Why: money for an order that is already cancelled must be recorded too, so that it is given back.
    @Transactional
    public AdminOrderResponse confirmPayment(Actor actor, String code, String note) {
        var order = lock(code);
        var expected = order.getPaymentMethod() == PaymentMethod.COD
                ? Set.of(OrderStatus.SHIPPING) : Set.of(OrderStatus.PENDING, OrderStatus.CANCELLED);
        if (order.getPaymentStatus() != PaymentStatus.UNPAID || !expected.contains(order.getStatus())) {
            throw OrderException.wrongStatus();
        }
        order.setPaymentStatus(PaymentStatus.PAID);
        payments.save(new Payment(order.getId(), order.getPaymentMethod(), order.getTotal(), note.strip(),
                accounts.email(actor.userId()), clock.instant()));
        if (order.getStatus() == OrderStatus.CANCELLED) {
            workflow.requestRefund(order);
        }
        audit.record(actor, "PAYMENT_CONFIRMED", target(order), null, new Money(order.getTotal(), note.strip()));
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse ship(long userId, String code, ShipRequest request) {
        var order = lock(code);
        if (order.getCancelRequest() != null) {
            throw OrderException.conflict("CANCEL_REQUESTED", "Khách đang xin hủy đơn. Hãy trả lời khách trước khi giao");
        }
        var before = order.getStatus();
        var by = accounts.email(userId);
        workflow.move(order, OrderStatus.SHIPPING, by, "");
        var document = before == OrderStatus.PROCESSING ? documents.issueReserved(userId, code, request.serials())
                : withCarrier(order).getDocumentId();
        shipments.save(new Shipment(order.getId(), request.carrier().strip(), request.trackingCode().strip(),
                document, by, clock.instant()));
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse deliveryFailed(long userId, String code, String reason) {
        var order = lock(code);
        workflow.move(order, OrderStatus.DELIVERY_FAILED, accounts.email(userId), reason.strip());
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse takeBack(long userId, String code) {
        var order = lock(code);
        if (order.getStatus() != OrderStatus.DELIVERY_FAILED) {
            throw OrderException.wrongStatus();
        }
        var shipment = withCarrier(order);
        shipment.takenBack(documents.takeBack(userId, code, shipment.getDocumentId()));
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse complete(long userId, String code) {
        var order = lock(code);
        if (order.getPaymentStatus() != PaymentStatus.PAID) {
            throw OrderException.conflict("NOT_PAID", "Hãy xác nhận đã thu đủ tiền trước khi hoàn thành đơn");
        }
        workflow.move(order, OrderStatus.COMPLETED, accounts.email(userId), "");
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse cancel(long userId, String code, String reason) {
        var order = lock(code);
        workflow.cancel(order, accounts.email(userId), reason.strip());
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse declineCancel(String code) {
        var order = lock(code);
        order.setCancelRequest(null);
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse approveRefund(Actor actor, String code) {
        var order = lock(code);
        var refund = refunds.findByOrderId(order.getId()).filter(due -> due.getApprovedAt() == null)
                .orElseThrow(OrderException::wrongStatus);
        refund.approve(accounts.email(actor.userId()), clock.instant());
        order.setPaymentStatus(PaymentStatus.REFUNDED);
        audit.record(actor, "REFUND_APPROVED", target(order), null, new Money(refund.getAmount(), ""));
        return views.forStaff(order);
    }

    private Order lock(String code) {
        return orders.lockByCode(code).orElseThrow(OrderProcessing::missing);
    }

    private Shipment withCarrier(Order order) {
        var shipment = shipments.findFirstByOrderIdOrderByIdDesc(order.getId()).orElseThrow();
        if (shipment.getReturnDocumentId() != null) {
            throw OrderException.conflict("GOODS_BACK", "Hàng đã về kho. Hãy hủy đơn này");
        }
        return shipment;
    }

    private static AuditTarget target(Order order) {
        return new AuditTarget("ORDER", order.getId(), order.getCode());
    }

    private static OrderException missing() {
        return OrderException.notFound("đơn hàng này");
    }
}
