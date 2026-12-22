package com.buildpc.order.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import com.buildpc.common.address.Province;
import com.buildpc.order.dto.OrderLine;
import com.buildpc.order.dto.OrderLineRequest;
import com.buildpc.order.dto.OrderPreview;
import com.buildpc.order.dto.PaymentMethod;
import com.buildpc.payment.service.GatewayService;
import com.buildpc.product.dto.VariantOffer;
import com.buildpc.product.service.VariantCatalog;
import com.buildpc.promotion.dto.FlashUse;
import com.buildpc.promotion.dto.Goods;
import com.buildpc.promotion.service.DiscountService;
import com.buildpc.setting.service.StoreSettingService;
import com.buildpc.shipping.service.ShippingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class OrderPricing {

    record Quote(OrderPreview preview, List<FlashUse> flash) {
    }

    private final VariantCatalog catalog;
    private final ShippingService shipping;
    private final StoreSettingService settings;
    private final GatewayService gateways;
    private final DiscountService discounts;

    Quote price(long userId, Province province, List<OrderLineRequest> requested,
            List<Map<Long, Integer>> assemblies, String couponCode) {
        var ids = requested.stream().map(OrderLineRequest::variantId).toList();
        if (Set.copyOf(ids).size() < ids.size()) {
            throw OrderException.conflict("DUPLICATE_LINE", "Mỗi sản phẩm chỉ được có một dòng trong đơn");
        }
        var offers = catalog.offers(ids);
        requested.forEach(line -> requireOnSale(offers.get(line.variantId())));
        var discount = discounts.of(requested.stream().map(line -> new Goods(line.variantId(),
                offers.get(line.variantId()).categoryId(), offers.get(line.variantId()).priceFor(line.quantity()),
                line.quantity())).toList(), userId, couponCode);
        var lines = requested.stream().map(line -> toLine(line, offers.get(line.variantId()),
                discount.byVariant().getOrDefault(line.variantId(), 0L))).toList();
        var flash = requested.stream().filter(line -> offers.get(line.variantId()).usesFlash(line.quantity()))
                .map(line -> new FlashUse(offers.get(line.variantId()).flash().promotionId(), line.variantId(),
                        line.quantity())).toList();
        var subtotal = lines.stream().mapToLong(line -> line.unitPrice() * line.quantity()).sum();
        var fee = shipping.quote(province).fee();
        var assembly = assemblies.isEmpty() ? 0 : assemblies.size() * settings.assemblyFee()
                .orElseThrow(() -> OrderException.conflict("ASSEMBLY_CLOSED", "Cửa hàng hiện không nhận lắp ráp"));
        var bankReady = settings.bank().ready();
        var methods = Stream.of(PaymentMethod.values()).filter(method -> switch (method) {
            case COD -> true;
            case BANK_TRANSFER -> bankReady;
            case ONLINE -> !gateways.all().isEmpty();
        }).toList();
        return new Quote(new OrderPreview(lines, subtotal, discount.all(), discount.couponProblem(), fee, assembly,
                subtotal - discount.total() + fee + assembly, methods), flash);
    }

    private static void requireOnSale(VariantOffer offer) {
        if (offer == null || !offer.onSale()) {
            throw OrderException.conflict("NOT_SOLD",
                    (offer == null ? "Có sản phẩm" : offer.name()) + " không còn bán nữa. Vui lòng xem lại giỏ hàng");
        }
    }

    private static OrderLine toLine(OrderLineRequest line, VariantOffer offer, long discount) {
        return new OrderLine(offer.variantId(), offer.sku(), offer.name(), offer.priceFor(line.quantity()),
                line.quantity(), discount, offer.warrantyMonths());
    }
}
