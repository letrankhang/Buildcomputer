package com.buildpc.order.service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import java.util.stream.Collectors;

import com.buildpc.assembly.service.AssemblyService;
import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.cart.service.CartOwner;
import com.buildpc.cart.service.CartService;
import com.buildpc.common.outbox.OutboxService;
import com.buildpc.common.security.SecretHash;
import com.buildpc.common.web.PageResponse;
import com.buildpc.identity.service.AddressService;
import com.buildpc.inventory.service.StockService;
import com.buildpc.order.dto.OrderLine;
import com.buildpc.order.dto.OrderPreview;
import com.buildpc.order.dto.OrderResponse;
import com.buildpc.order.dto.OrderStatus;
import com.buildpc.order.dto.OrderSummary;
import com.buildpc.order.dto.PaymentMethod;
import com.buildpc.order.dto.PlaceOrderRequest;
import com.buildpc.order.dto.PreviewRequest;
import com.buildpc.order.dto.ShipTo;
import com.buildpc.order.entity.Order;
import com.buildpc.order.entity.OrderItem;
import com.buildpc.order.repository.IdempotencyKeys;
import com.buildpc.order.repository.IdempotencyKeys.Used;
import com.buildpc.order.repository.OrderRepository;
import com.buildpc.promotion.dto.Discount;
import com.buildpc.promotion.service.DiscountService;
import com.buildpc.setting.service.StoreSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class OrderService {

    static final String PLACED = "order.placed";
    private static final String CODE_LETTERS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final int CODE_LENGTH = 8;
    private static final Duration ONLINE_TIME = Duration.ofMinutes(15);

    record OrderEvent(String code) {
    }

    private final OrderRepository orders;
    private final IdempotencyKeys keys;
    private final OrderPricing pricing;
    private final OrderMachines machines;
    private final DiscountService discounts;
    private final AssemblyService assembly;
    private final AddressService addresses;
    private final StockService stocks;
    private final CartService carts;
    private final ActorDirectory accounts;
    private final OutboxService outbox;
    private final StoreSettingService settings;
    private final OrderViews views;
    private final OrderWorkflow workflow;
    private final JsonMapper json;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Transactional(readOnly = true)
    public OrderPreview preview(long userId, PreviewRequest request) {
        return pricing.price(userId, request.province(), request.lines(),
                machines.chosen(userId, request.assemblyIds(), request.lines()), request.couponCode()).preview();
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
        var assemblies = machines.chosen(userId, request.assemblyIds(), request.lines());
        var quote = pricing.price(userId, shipTo.province(), request.lines(), assemblies, request.couponCode());
        var price = quote.preview();
        if (price.couponProblem() != null) {
            throw OrderException.conflict("COUPON_INVALID", price.couponProblem());
        }
        if (!price.total().equals(request.expectedTotal())) {
            throw OrderException.conflict("PRICE_CHANGED",
                    "Giá hoặc phí giao hàng vừa thay đổi. Vui lòng xem lại tổng tiền rồi đặt lại");
        }
        if (!price.paymentMethods().contains(request.paymentMethod())) {
            throw OrderException.conflict("PAYMENT_UNAVAILABLE", "Cửa hàng chưa nhận cách thanh toán này");
        }
        stocks.reserve(code, price.lines().stream()
                .collect(Collectors.toMap(OrderLine::variantId, OrderLine::quantity)));
        discounts.take(code, userId, request.couponCode(), quote.flash());

        var order = new Order();
        order.setCode(code);
        order.setUserId(userId);
        order.setPaymentMethod(request.paymentMethod());
        order.setSubtotal(price.subtotal());
        order.setDiscounts(price.discounts());
        order.setDiscount(price.discounts().stream().mapToLong(Discount::amount).sum());
        order.setShippingFee(price.shippingFee());
        order.setAssemblyFee(price.assemblyFee());
        order.setTotal(price.total());
        order.setMachines(machines.of(price.lines(), assemblies));
        order.setShipTo(shipTo);
        order.setInvoiceInfo(request.invoice());
        order.setNote(request.note().strip());
        order.setCreatedAt(now);
        order.setExpiresAt(switch (request.paymentMethod()) {
            case COD -> null;
            case BANK_TRANSFER -> now.plus(settings.bank().transferTime());
            case ONLINE -> now.plus(ONLINE_TIME);
        });
        price.lines().forEach(line -> order.getItems().add(new OrderItem(line)));
        order.moveTo(OrderStatus.PENDING, accounts.email(userId), "", now);
        orders.save(order);
        carts.remove(new CartOwner(userId, null), price.lines().stream().map(OrderLine::variantId).toList());
        outbox.publish(PLACED, new OrderEvent(code));
        return views.full(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse ofUser(long userId, String code) {
        return orders.findByCodeAndUserId(code, userId).map(views::full)
                .orElseThrow(() -> OrderException.notFound("đơn hàng này"));
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderSummary> ofUser(long userId, int page, int size) {
        var found = orders.findByUserIdOrderByIdDesc(userId, PageRequest.of(page, size));
        return new PageResponse<>(found.map(views::summary).getContent(), page, size, found.getTotalElements());
    }

    @Transactional
    public OrderResponse cancel(long userId, String code, String reason) {
        var order = orders.lockOwn(code, userId).orElseThrow(() -> OrderException.notFound("đơn hàng này"));
        switch (order.getStatus()) {
            case PENDING -> workflow.cancel(order, accounts.email(userId), reason.strip());
            case PROCESSING -> {
                order.setCancelRequest(reason.strip());
                assembly.hold(code, true);
            }
            default -> throw OrderException.wrongStatus();
        }
        return views.full(order);
    }

    @Transactional
    public int cancelExpired(int size) {
        var expired = orders.lockExpired(clock.instant(), size);
        for (var order : expired) {
            workflow.cancel(order, null, "Quá hạn thanh toán");
        }
        return expired.size();
    }

    private ShipTo shipTo(long userId, long addressId) {
        return addresses.list(userId).stream().filter(address -> address.id() == addressId).findFirst()
                .map(address -> new ShipTo(address.recipient(), address.phone(), address.province(), address.ward(),
                        address.street()))
                .orElseThrow(() -> OrderException.notFound("địa chỉ này"));
    }

    private String newCode() {
        return "DH" + random.ints(CODE_LENGTH, 0, CODE_LETTERS.length()).mapToObj(CODE_LETTERS::charAt)
                .map(String::valueOf).collect(Collectors.joining());
    }
}
