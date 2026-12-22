package com.buildpc.promotion.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.buildpc.common.security.Actor;
import com.buildpc.product.service.VariantCatalog;
import com.buildpc.promotion.dto.ComboRequest;
import com.buildpc.promotion.dto.ComboResponse;
import com.buildpc.promotion.repository.ComboStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ComboService {

    private static final String KIND = "COMBO";

    private final ComboStore combos;
    private final PromotionBook book;
    private final VariantCatalog catalog;

    @Transactional(readOnly = true)
    public List<ComboResponse> all() {
        var all = combos.all();
        var names = catalog.describe(all.stream().flatMap(combo -> combo.parts().keySet().stream())
                .collect(Collectors.toSet()));
        return all.stream().map(combo -> new ComboResponse(combo.id(), combo.schedule(), combo.discount(),
                combo.parts().entrySet().stream().map(part -> new ComboResponse.Item(names.get(part.getKey()).sku(),
                        names.get(part.getKey()).name(), part.getValue())).toList())).toList();
    }

    @Transactional
    public void save(Actor actor, Long id, ComboRequest request) {
        var parts = new LinkedHashMap<Long, Integer>();
        request.items().forEach(item ->
                parts.merge(book.variant("items", item.sku()).id(), item.quantity(), Integer::sum));
        if (parts.values().stream().mapToInt(Integer::intValue).sum() < 2) {
            throw PromotionException.invalid("items", "Combo cần ít nhất hai sản phẩm");
        }
        var price = catalog.offers(parts.keySet()).values().stream()
                .mapToLong(offer -> offer.listPrice() * parts.get(offer.variantId())).sum();
        if (request.discount() >= price) {
            throw PromotionException.invalid("discount", "Mức giảm phải nhỏ hơn giá của cả combo");
        }
        var saved = book.save(actor, id, KIND, request.schedule(), Map.of("discount", request.discount(), "items",
                request.items().stream().map(item -> item.sku() + " x " + item.quantity()).toList()));
        combos.save(saved, request.discount(), parts);
    }
}
