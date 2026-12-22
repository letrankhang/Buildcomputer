package com.buildpc.promotion.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.buildpc.common.security.Actor;
import com.buildpc.product.service.VariantCatalog;
import com.buildpc.promotion.dto.FlashSaleRequest;
import com.buildpc.promotion.dto.FlashSaleResponse;
import com.buildpc.promotion.repository.FlashSaleStore;
import com.buildpc.promotion.repository.FlashSaleStore.Item;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FlashSaleService {

    private static final String KIND = "FLASH_SALE";

    private final FlashSaleStore sales;
    private final PromotionBook book;
    private final VariantCatalog catalog;

    @Transactional(readOnly = true)
    public List<FlashSaleResponse> all() {
        var all = sales.all();
        var names = catalog.describe(all.stream().map(Item::variantId).collect(Collectors.toSet()));
        return all.stream().collect(Collectors.groupingBy(Item::promotionId, LinkedHashMap::new, Collectors.toList()))
                .entrySet().stream().map(sale -> new FlashSaleResponse(sale.getKey(),
                        sale.getValue().getFirst().schedule(), sale.getValue().stream().map(item ->
                                new FlashSaleResponse.Item(names.get(item.variantId()).sku(),
                                        names.get(item.variantId()).name(), item.price(), item.quantity(),
                                        item.sold())).toList())).toList();
    }

    @Transactional
    public void save(Actor actor, Long id, FlashSaleRequest request) {
        var wanted = new LinkedHashMap<Long, FlashSaleRequest.Item>();
        for (var item : request.items()) {
            if (wanted.put(book.variant("items", item.sku()).id(), item) != null) {
                throw PromotionException.invalid("items", "Mã SKU " + item.sku() + " bị nhập hai lần");
            }
        }
        catalog.offers(wanted.keySet()).values().stream()
                .filter(offer -> wanted.get(offer.variantId()).price() >= offer.listPrice()).findFirst()
                .ifPresent(offer -> {
                    throw PromotionException.invalid("items",
                            "Giá Flash Sale của " + offer.sku() + " phải nhỏ hơn giá niêm yết");
                });
        var saved = book.save(actor, id, KIND, request.schedule(), Map.of("items", request.items().stream()
                .map(item -> item.sku() + ": " + item.price() + "đ x " + item.quantity()).toList()));
        if (request.schedule().active() && sales.overlaps(saved, request.schedule(), wanted.keySet())) {
            throw PromotionException.conflict("FLASH_SALE_OVERLAPS",
                    "Có sản phẩm đang nằm trong một Flash Sale khác cùng thời gian");
        }
        for (var item : sales.all()) {
            var next = item.promotionId() == saved ? wanted.get(item.variantId()) : null;
            if (item.promotionId() == saved && item.sold() > (next == null ? 0 : next.quantity())) {
                throw PromotionException.conflict("FLASH_SALE_SOLD",
                        "Đã bán " + item.sold() + " sản phẩm theo giá này nên không thể bỏ hoặc giảm số lượng dưới mức đó");
            }
        }
        sales.keepOnly(saved, wanted.keySet());
        wanted.forEach((variantId, item) -> sales.put(saved, variantId, item.price(), item.quantity()));
    }
}
