package com.buildpc.order.service;

import com.buildpc.assembly.dto.TicketSummary;
import com.buildpc.assembly.service.AssemblyService;
import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.inventory.service.StockDocumentService;
import com.buildpc.order.dto.AdminOrderResponse.Handled;
import com.buildpc.order.dto.AdminOrderResponse.RefundInfo;
import com.buildpc.order.dto.AdminOrderResponse.StaffStep;
import com.buildpc.order.dto.AdminOrderResponse;
import com.buildpc.order.dto.OrderResponse;
import com.buildpc.order.dto.OrderStatus;
import com.buildpc.order.dto.OrderStep;
import com.buildpc.order.dto.OrderSummary;
import com.buildpc.order.dto.PaymentMethod;
import com.buildpc.order.dto.PaymentStatus;
import com.buildpc.order.dto.ShipmentInfo;
import com.buildpc.order.dto.TransferInfo;
import com.buildpc.order.entity.Order;
import com.buildpc.order.entity.OrderItem;
import com.buildpc.order.entity.Shipment;
import com.buildpc.order.repository.PaymentRepository;
import com.buildpc.order.repository.RefundRepository;
import com.buildpc.order.repository.ShipmentRepository;
import com.buildpc.payment.service.GatewayService;
import com.buildpc.shipping.service.CarrierService;
import com.buildpc.setting.service.StoreSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class OrderViews {

    private final ShipmentRepository shipments;
    private final PaymentRepository payments;
    private final RefundRepository refunds;
    private final AssemblyService assembly;
    private final GatewayService gateways;
    private final CarrierService carriers;
    private final StockDocumentService documents;
    private final ActorDirectory accounts;
    private final StoreSettingService settings;

    OrderSummary summary(Order order) {
        var items = order.getItems();
        return new OrderSummary(order.getCode(), order.getStatus(), order.getPaymentMethod(),
                order.getPaymentStatus(), order.getShipTo().recipient(), order.getTotal(),
                items.getFirst().getName(), items.stream().mapToInt(OrderItem::getQuantity).sum(),
                order.getCancelRequest() != null, order.getCreatedAt());
    }

    OrderResponse full(Order order) {
        var shipment = shipments.findFirstByOrderIdOrderByIdDesc(order.getId()).map(sent ->
                new ShipmentInfo(sent.getCarrier(), sent.getTrackingCode(), sent.getShippedAt(),
                        carriers.journey(sent.getProvider(), sent.getTrackingCode()))).orElse(null);
        return new OrderResponse(order.getCode(), order.getStatus(), order.getPaymentMethod(),
                order.getPaymentStatus(), order.getSubtotal(), order.getDiscounts(), order.getShippingFee(),
                order.getAssemblyFee(), order.getTotal(),
                order.getShipTo(), order.getInvoiceInfo(), order.getNote(), order.getCreatedAt(), transfer(order), order.payableOnlineUntil().orElse(null),
                assembly.find(order.getCode()).map(TicketSummary::status).orElse(null), shipment, order.getCancelRequest() != null,
                order.getItems().stream().map(OrderItem::toLine).toList(),
                order.getHistory().stream().map(step ->
                        new OrderStep(step.getStatus(), step.getNote(), step.getChangedAt())).toList());
    }

    AdminOrderResponse forStaff(Order order) {
        var payment = payments.findByOrderId(order.getId()).map(paid ->
                new Handled(paid.getConfirmedBy(), paid.getConfirmedAt(), paid.getNote())).orElse(null);
        var due = refunds.findByOrderIdOrderById(order.getId()).stream().map(refund -> new RefundInfo(refund.getId(),
                refund.getAmount(), refund.getApprovedAt() == null ? null
                        : new Handled(refund.getApprovedBy(), refund.getApprovedAt(), ""))).toList();
        var shipment = shipments.findFirstByOrderIdOrderByIdDesc(order.getId());
        var returned = shipment.filter(sent -> sent.getReturnDocumentId() != null).isPresent();
        var goods = documents.goods(order.getCode(), shipment.map(Shipment::getDocumentId)
                .or(() -> assembly.issuedGoods(order.getCode())).orElse(null));
        return new AdminOrderResponse(full(order), accounts.email(order.getUserId()), order.getCancelRequest(),
                payment, gateways.events(order.getCode()), due, returned, shipment.map(Shipment::getFailure).orElse(null), goods, order.getHistory().stream().map(step -> new StaffStep(step.getStatus(),
                        step.getNote(), step.getChangedAt(), step.getChangedBy())).toList());
    }

    private TransferInfo transfer(Order order) {
        var bank = settings.bank();
        var awaited = order.getPaymentMethod() == PaymentMethod.BANK_TRANSFER && bank.ready()
                && order.getStatus() == OrderStatus.PENDING && order.getPaymentStatus() == PaymentStatus.UNPAID;
        return awaited ? new TransferInfo(bank.name(), bank.account(), bank.owner(), order.getCode(),
                order.getTotal(), order.getExpiresAt()) : null;
    }
}
