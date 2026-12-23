package com.buildpc.order.service;

import com.buildpc.common.outbox.OutboxHandler;
import com.buildpc.common.outbox.OutboxMessage;
import com.buildpc.common.outbox.OutboxService;
import com.buildpc.order.dto.OrderStatus;
import com.buildpc.order.dto.PaymentStatus;
import com.buildpc.order.dto.TrackingRequest;
import com.buildpc.order.entity.Order;
import com.buildpc.order.entity.Shipment;
import com.buildpc.order.repository.OrderRepository;
import com.buildpc.order.repository.ShipmentRepository;
import com.buildpc.shipping.client.ParcelRejectedException;
import com.buildpc.shipping.dto.Parcel;
import com.buildpc.shipping.service.CarrierService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
class ParcelBooking implements OutboxHandler {

    private static final String REQUESTED = "order.parcel-requested";

    record ParcelRequested(String orderCode, long shipmentId) {
    }

    private record Booking(String provider, Parcel parcel) {
    }

    private final OrderRepository orders;
    private final ShipmentRepository shipments;
    private final CarrierService carriers;
    private final OutboxService outbox;
    private final TransactionTemplate transaction;
    private final JsonMapper json;

    void request(Order order, Shipment shipment) {
        shipment.setFailure(null);
        outbox.publish(REQUESTED, new ParcelRequested(order.getCode(), shipment.getId()));
    }

    void requestAgain(Order order) {
        var shipment = withoutTracking(order);
        if (shipment.getProvider() == null) {
            throw OrderException.wrongStatus();
        }
        request(order, shipment);
    }

    void enterByHand(Order order, TrackingRequest request) {
        var shipment = withoutTracking(order);
        var carrier = request.carrier().strip();
        if (!carrier.equals(shipment.getCarrier())) {
            shipment.setCarrier(carrier);
            shipment.setProvider(null);
        }
        shipment.setTrackingCode(request.trackingCode().strip());
        shipment.setFailure(null);
    }

    @Override
    public String eventType() {
        return REQUESTED;
    }

    @Override
    public void handle(OutboxMessage message) {
        var event = json.readValue(message.payloadJson(), ParcelRequested.class);
        var booking = transaction.execute(status -> booking(event));
        if (booking == null) {
            return;
        }
        try {
            var trackingCode = carriers.create(booking.provider(), booking.parcel());
            transaction.executeWithoutResult(status -> keep(event, trackingCode));
        } catch (ParcelRejectedException e) {
            transaction.executeWithoutResult(status -> fail(event, e.getMessage()));
        } catch (RuntimeException e) {
            transaction.executeWithoutResult(status -> fail(event, "Không kết nối được hãng, hệ thống đang thử lại"));
            throw e;
        }
    }

    private Booking booking(ParcelRequested event) {
        var order = orders.findByCode(event.orderCode()).orElseThrow();
        var shipment = shipments.findById(event.shipmentId()).orElseThrow();
        if (!waits(order, shipment)) {
            return null;
        }
        var to = order.getShipTo();
        var collect = order.getPaymentStatus() == PaymentStatus.UNPAID ? order.getTotal() : 0;
        return new Booking(shipment.getProvider(), new Parcel(order.getCode() + "-" + shipment.getId(),
                to.recipient(), to.phone(),
                String.join(", ", to.street(), to.ward(), to.province().label()), collect));
    }

    private void keep(ParcelRequested event, String trackingCode) {
        var order = orders.lockByCode(event.orderCode()).orElseThrow();
        var shipment = shipments.findById(event.shipmentId()).orElseThrow();
        if (waits(order, shipment)) {
            shipment.setTrackingCode(trackingCode);
            shipment.setFailure(null);
        } else {
            log.warn("Order {} no longer needs parcel {}. FIX: cancel it at the carrier", order.getCode(), trackingCode);
        }
    }

    private void fail(ParcelRequested event, String reason) {
        var order = orders.lockByCode(event.orderCode()).orElseThrow();
        var shipment = shipments.findById(event.shipmentId()).orElseThrow();
        if (waits(order, shipment)) {
            shipment.setFailure(reason);
        }
    }

    private static boolean waits(Order order, Shipment shipment) {
        return order.getStatus() == OrderStatus.SHIPPING && shipment.getProvider() != null
                && shipment.getTrackingCode() == null;
    }

    private Shipment withoutTracking(Order order) {
        var shipment = shipments.findFirstByOrderIdOrderByIdDesc(order.getId()).orElseThrow(OrderException::wrongStatus);
        if (order.getStatus() != OrderStatus.SHIPPING || shipment.getTrackingCode() != null) {
            throw OrderException.wrongStatus();
        }
        return shipment;
    }
}
