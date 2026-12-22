package com.buildpc.product.service;

import com.buildpc.catalog.service.BrandRenamed;
import com.buildpc.catalog.service.BrandService;
import com.buildpc.common.text.PlainText;
import com.buildpc.product.entity.ProductVariant;
import com.buildpc.product.repository.ProductRepository;
import com.buildpc.product.repository.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SearchTexts {

    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final BrandService brands;

    void write(ProductVariant variant) {
        var product = variant.getProduct();
        var brand = brands.all().stream().filter(item -> item.id().equals(product.getBrandId())).findFirst()
                .orElseThrow().name();
        variant.setSearchText(PlainText.fold(
                String.join(" ", product.getName(), variant.getName(), variant.getSku(), brand)));
    }

    void rewrite(long productId) {
        variants.findByProductIdOrderByPositionAscIdAsc(productId).forEach(this::write);
    }

    @EventListener
    void rewriteAfterRename(BrandRenamed event) {
        products.findIdsByBrandId(event.brandId()).forEach(this::rewrite);
    }
}
