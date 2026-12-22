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
import com.buildpc.setting.service.StoreSettingService;
import com.buildpc.shipping.service.ShippingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class OrderPricing {

    private final VariantCatalog catalog;
    private final ShippingService shipping;
    private final StoreSettingService settings;
    private final GatewayService gateways;

    OrderPreview price(Province province, List<OrderLineRequest> requested, List<Map<Long, Integer>> assemblies) {
        var ids = requested.stream().map(OrderLineRequest::variantId).toList();
        if (Set.copyOf(ids).size() < ids.size()) {
            throw OrderException.conflict("DUPLICATE_LINE", "Mỗi sản phẩm chỉ được có một dòng trong đơn");
        }
        var offers = catalog.offers(ids);
        var lines = requested.stream().map(line -> toLine(line, offers.get(line.variantId()))).toList();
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
        return new OrderPreview(lines, subtotal, fee, assembly, subtotal + fee + assembly, methods);
    }

    private static OrderLine toLine(OrderLineRequest line, VariantOffer offer) {
        if (offer == null || !offer.onSale()) {
            throw OrderException.conflict("NOT_SOLD",
                    (offer == null ? "Có sản phẩm" : offer.name()) + " không còn bán nữa. Vui lòng xem lại giỏ hàng");
        }
        return new OrderLine(offer.variantId(), offer.sku(), offer.name(), offer.price(), line.quantity(),
                offer.warrantyMonths());
    }
}
