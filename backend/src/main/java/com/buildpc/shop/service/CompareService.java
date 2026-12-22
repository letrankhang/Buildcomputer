package com.buildpc.shop.service;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.buildpc.shop.dto.Comparison;
import com.buildpc.shop.dto.Comparison.Row;
import com.buildpc.shop.dto.ProductCard;
import com.buildpc.shop.dto.ShopProduct;
import com.buildpc.shop.dto.ShopVariant.SpecValue;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CompareService {

    private final ShopService shop;

    @Transactional(readOnly = true)
    public Comparison compare(List<Long> productIds) {
        var cards = shop.cards(productIds);
        var products = cards.stream().map(card -> shop.product(card.slug())).toList();
        if (products.stream().map(ShopProduct::compareGroup).distinct().count() > 1) {
            throw ShopException.conflict("COMPARE_MIXED", "Chỉ so sánh được các sản phẩm cùng danh mục");
        }
        var known = products.stream().map(product -> product.variants().getFirst().specs().stream()
                .collect(Collectors.toMap(SpecValue::label, SpecValue::value))).toList();
        var specs = products.stream().flatMap(product -> product.variants().getFirst().specs().stream())
                .map(SpecValue::label).distinct()
                .map(label -> row(label, known.stream().map(each -> each.getOrDefault(label, "")).toList()));
        return new Comparison(cards, Stream.concat(Stream.of(
                row("Thương hiệu", products.stream().map(ShopProduct::brandName).toList()),
                row("Bảo hành", products.stream().map(each -> each.warrantyMonths() + " tháng").toList())), specs)
                .toList());
    }

    private static Row row(String label, List<String> values) {
        return new Row(label, values, values.stream().distinct().count() > 1);
    }
}
