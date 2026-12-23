package com.buildpc.order.service;

import java.time.Clock;
import java.util.Set;

import com.buildpc.assembly.service.AssemblyService;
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
import com.buildpc.order.dto.TrackingRequest;
import com.buildpc.order.entity.Order;
import com.buildpc.order.entity.Payment;
import com.buildpc.order.entity.Refund;
import com.buildpc.order.entity.Shipment;
import com.buildpc.order.repository.OrderRepository;
import com.buildpc.order.repository.PaymentRepository;
import com.buildpc.order.repository.RefundRepository;
import com.buildpc.order.repository.ShipmentRepository;
import com.buildpc.shipping.service.CarrierService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderProcessing {

    private record Status(OrderStatus status) {
    }

    private record Money(long amount, String note) {
    }

    private final OrderRepository orders;
    private final ShipmentRepository shipments;
    private final PaymentRepository payments;
    private final RefundRepository refunds;
    private final StockDocumentService documents;
    private final AssemblyService assembly;
    private final CarrierService carriers;
    private final ParcelBooking parcels;
    private final OrderWorkflow workflow;
    private final OrderViews views;
    private final ActorDirectory accounts;
    private final AuditService audit;
    private final ApplicationEventPublisher events;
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
    public AdminOrderResponse confirm(Actor actor, String code) {
        var order = lock(code);
        if (order.getPaymentMethod() != PaymentMethod.COD && order.getPaymentStatus() != PaymentStatus.PAID) {
            throw OrderException.conflict("NOT_PAID", "Đơn trả trước chỉ được xác nhận sau khi đã nhận tiền");
        }
        move(actor, order, OrderStatus.PROCESSING, "");
        if (!order.getMachines().isEmpty()) {
            assembly.open(code, order.getMachines());
        }
        return views.forStaff(order);
    }

    // Why: money for an order that is already cancelled must be recorded too, so that it is given back.
    @Transactional
    public AdminOrderResponse confirmPayment(Actor actor, String code, String note) {
        var order = lock(code);
        var expected = switch (order.getPaymentMethod()) {
            case COD -> Set.of(OrderStatus.SHIPPING);
            case BANK_TRANSFER -> Set.of(OrderStatus.PENDING, OrderStatus.CANCELLED);
            case ONLINE -> Set.<OrderStatus>of();
        };
        if (order.getPaymentStatus() != PaymentStatus.UNPAID || !expected.contains(order.getStatus())) {
            throw OrderException.wrongStatus();
        }
        order.setPaymentStatus(PaymentStatus.PAID);
        payments.save(new Payment(order.getId(), order.getPaymentMethod(), order.getTotal(), note.strip(),
                accounts.email(actor.userId()), clock.instant()));
        if (order.getStatus() == OrderStatus.CANCELLED) {
            workflow.requestRefund(order, order.getTotal());
        }
        audit.record(actor, "PAYMENT_CONFIRMED", target(order), null, new Money(order.getTotal(), note.strip()));
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse ship(Actor actor, String code, ShipRequest request) {
        if ((request.provider() == null) == (request.tracking() == null)) {
            throw OrderException.conflict("CARRIER_MISSING", "Chọn hãng đã kết nối hoặc nhập mã vận đơn");
        }
        var order = lock(code);
        if (order.getCancelRequest() != null) {
            throw OrderException.conflict("CANCEL_REQUESTED", "Khách đang xin hủy đơn. Hãy trả lời khách trước khi giao");
        }
        var before = order.getStatus();
        move(actor, order, OrderStatus.SHIPPING, "");
        var by = accounts.email(actor.userId());
        var document = before == OrderStatus.PROCESSING
                ? assembly.finishedGoods(code).orElseGet(() -> documents.issueReserved(by, code, request.serials()))
                : withCarrier(order).getDocumentId();
        var tracking = request.tracking();
        if (request.provider() == null) {
            shipments.save(new Shipment(order.getId(), null, tracking.carrier().strip(),
                    tracking.trackingCode().strip(), document, by, clock.instant()));
        } else {
            parcels.request(order, shipments.save(new Shipment(order.getId(), request.provider(),
                    carriers.name(request.provider()), null, document, by, clock.instant())));
        }
        return views.forStaff(order);
    }

    // Why: the ticket is locked too, because its parts can leave the warehouse at the same moment.
    @Transactional
    public AdminOrderResponse chooseWarehouse(Actor actor, String code, long warehouseId) {
        var order = lock(code);
        if (!Set.of(OrderStatus.PENDING, OrderStatus.PROCESSING).contains(order.getStatus())) {
            throw OrderException.wrongStatus();
        }
        assembly.lock(code);
        documents.shipFrom(accounts.email(actor.userId()), code, warehouseId);
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse requestParcelAgain(String code) {
        var order = lock(code);
        parcels.requestAgain(order);
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse enterTracking(String code, TrackingRequest request) {
        var order = lock(code);
        parcels.enterByHand(order, request);
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse deliveryFailed(Actor actor, String code, String reason) {
        var order = lock(code);
        move(actor, order, OrderStatus.DELIVERY_FAILED, reason.strip());
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse takeBack(Actor actor, String code) {
        var order = lock(code);
        if (order.getStatus() != OrderStatus.DELIVERY_FAILED) {
            throw OrderException.wrongStatus();
        }
        var shipment = withCarrier(order);
        shipment.takenBack(documents.takeBack(accounts.email(actor.userId()), code, shipment.getDocumentId()));
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse complete(Actor actor, String code) {
        var order = lock(code);
        if (order.getPaymentStatus() != PaymentStatus.PAID) {
            throw OrderException.conflict("NOT_PAID", "Hãy xác nhận đã thu đủ tiền trước khi hoàn thành đơn");
        }
        move(actor, order, OrderStatus.COMPLETED, "");
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse cancel(Actor actor, String code, String reason) {
        var order = lock(code);
        var before = order.getStatus();
        workflow.cancel(order, accounts.email(actor.userId()), reason.strip());
        recordStatus(actor, order, before);
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse declineCancel(String code) {
        var order = lock(code);
        order.setCancelRequest(null);
        assembly.hold(code, false);
        return views.forStaff(order);
    }

    @Transactional
    public AdminOrderResponse approveRefund(Actor actor, String code, long id) {
        var order = lock(code);
        var all = refunds.findByOrderIdOrderById(order.getId());
        var refund = all.stream().filter(due -> due.getId() == id).findFirst()
                .orElseThrow(() -> OrderException.notFound("khoản hoàn tiền này"));
        if (refund.getApprovedAt() != null) {
            throw OrderException.wrongStatus();
        }
        refund.approve(accounts.email(actor.userId()), clock.instant());
        var paidBack = all.stream().filter(due -> due.getApprovedAt() != null).mapToLong(Refund::getAmount).sum();
        order.setPaymentStatus(order.getStatus() == OrderStatus.CANCELLED || paidBack >= order.getTotal()
                ? PaymentStatus.REFUNDED : PaymentStatus.PARTLY_REFUNDED);
        if (order.getStatus() == OrderStatus.COMPLETED) {
            events.publishEvent(new RefundApproved(code, refund.getId(), refund.getAmount()));
        }
        audit.record(actor, "REFUND_APPROVED", target(order), null, new Money(refund.getAmount(), ""));
        return views.forStaff(order);
    }

    private void move(Actor actor, Order order, OrderStatus next, String note) {
        var before = order.getStatus();
        workflow.move(order, next, accounts.email(actor.userId()), note);
        recordStatus(actor, order, before);
    }

    private void recordStatus(Actor actor, Order order, OrderStatus before) {
        audit.record(actor, "ORDER_STATUS_CHANGED", target(order), new Status(before), new Status(order.getStatus()));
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
