package com.buildpc.order.service;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.UUID;
import java.util.stream.Collectors;

import com.buildpc.order.repository.IdempotencyKeys.Used;
import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.cart.service.CartOwner;
import com.buildpc.cart.service.CartService;
import com.buildpc.common.outbox.OutboxService;
import com.buildpc.common.security.SecretHash;
import com.buildpc.identity.service.AddressService;
import com.buildpc.inventory.service.StockService;
import com.buildpc.order.dto.OrderLine;
import com.buildpc.order.dto.OrderPreview;
import com.buildpc.order.dto.OrderResponse;
import com.buildpc.order.dto.OrderStatus;
import com.buildpc.order.dto.PaymentMethod;
import com.buildpc.order.dto.PaymentStatus;
import com.buildpc.order.dto.PlaceOrderRequest;
import com.buildpc.order.dto.PreviewRequest;
import com.buildpc.order.dto.ShipTo;
import com.buildpc.order.dto.TransferInfo;
import com.buildpc.order.entity.Order;
import com.buildpc.order.entity.OrderItem;
import com.buildpc.order.repository.IdempotencyKeys;
import com.buildpc.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class OrderService {

    static final String PLACED = "order.placed";
    static final String EXPIRED = "order.expired";
    private static final String CODE_LETTERS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final int CODE_LENGTH = 8;

    record OrderEvent(String code) {
    }

    private final OrderRepository orders;
    private final IdempotencyKeys keys;
    private final OrderPricing pricing;
    private final AddressService addresses;
    private final StockService stocks;
    private final CartService carts;
    private final ActorDirectory accounts;
    private final OutboxService outbox;
    private final OrderProperties properties;
    private final JsonMapper json;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Transactional(readOnly = true)
    public OrderPreview preview(PreviewRequest request) {
        return pricing.price(request.province(), request.lines());
    }

    @Transactional
    public OrderResponse place(long userId, UUID key, PlaceOrderRequest request) {
        var now = clock.instant();
        var code = newCode();
        var hash = SecretHash.sha256(json.writeValueAsString(request));
        var used = keys.claim(userId, key, new Used(hash, code), now);
        if (used.isPresent()) {
            if (!used.get().requestHash().equals(hash)) {
                throw OrderException.keyReused();
            }
            return ofUser(userId, used.get().orderCode());
        }
        var shipTo = shipTo(userId, request.addressId());
        var price = pricing.price(shipTo.province(), request.lines());
        if (!price.total().equals(request.expectedTotal())) {
            throw OrderException.conflict("PRICE_CHANGED",
                    "Giá hoặc phí giao hàng vừa thay đổi. Vui lòng xem lại tổng tiền rồi đặt lại");
        }
        if (!price.paymentMethods().contains(request.paymentMethod())) {
            throw OrderException.conflict("PAYMENT_UNAVAILABLE", "Cửa hàng chưa nhận cách thanh toán này");
        }
        stocks.reserve(code, price.lines().stream()
                .collect(Collectors.toMap(OrderLine::variantId, OrderLine::quantity)));

        var order = new Order();
        order.setCode(code);
        order.setUserId(userId);
        order.setPaymentMethod(request.paymentMethod());
        order.setSubtotal(price.subtotal());
        order.setShippingFee(price.shippingFee());
        order.setTotal(price.total());
        order.setShipTo(shipTo);
        order.setInvoiceInfo(request.invoice());
        order.setNote(request.note().strip());
        order.setCreatedAt(now);
        if (request.paymentMethod() == PaymentMethod.BANK_TRANSFER) {
            order.setExpiresAt(now.plus(properties.transferTime()));
        }
        price.lines().forEach(line -> order.getItems().add(new OrderItem(line)));
        order.moveTo(OrderStatus.PENDING, accounts.email(userId), "", now);
        orders.save(order);
        carts.remove(new CartOwner(userId, null), price.lines().stream().map(OrderLine::variantId).toList());
        outbox.publish(PLACED, new OrderEvent(code));
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse ofUser(long userId, String code) {
        return orders.findByCodeAndUserId(code, userId).map(this::toResponse)
                .orElseThrow(() -> OrderException.notFound("đơn hàng này"));
    }

    @Transactional
    public int cancelExpired(int size) {
        var now = clock.instant();
        var expired = orders.lockExpired(now, size);
        for (var order : expired) {
            order.moveTo(OrderStatus.CANCELLED, null, "Quá hạn chuyển khoản", now);
            stocks.release(order.getCode());
            outbox.publish(EXPIRED, new OrderEvent(order.getCode()));
        }
        return expired.size();
    }

    private ShipTo shipTo(long userId, long addressId) {
        return addresses.list(userId).stream().filter(address -> address.id() == addressId).findFirst()
                .map(address -> new ShipTo(address.recipient(), address.phone(), address.province(), address.ward(),
                        address.street()))
                .orElseThrow(() -> OrderException.notFound("địa chỉ này"));
    }

    OrderResponse toResponse(Order order) {
        var bank = properties.bank();
        var awaited = order.getPaymentMethod() == PaymentMethod.BANK_TRANSFER && bank.ready()
                && order.getStatus() == OrderStatus.PENDING && order.getPaymentStatus() == PaymentStatus.UNPAID;
        var transfer = awaited ? new TransferInfo(bank.name(), bank.account(), bank.owner(), order.getCode(),
                order.getTotal(), order.getExpiresAt()) : null;
        return new OrderResponse(order.getCode(), order.getStatus(), order.getPaymentMethod(),
                order.getPaymentStatus(), order.getSubtotal(), order.getShippingFee(), order.getTotal(),
                order.getShipTo(), order.getInvoiceInfo(), order.getNote(), order.getCreatedAt(), transfer,
                order.getItems().stream().map(item -> new OrderLine(item.getVariantId(), item.getSku(), item.getName(),
                        item.getUnitPrice(), item.getQuantity(), item.getWarrantyMonths())).toList());
    }

    private String newCode() {
        return "DH" + random.ints(CODE_LENGTH, 0, CODE_LETTERS.length()).mapToObj(CODE_LETTERS::charAt)
                .map(String::valueOf).collect(Collectors.joining());
    }
}
