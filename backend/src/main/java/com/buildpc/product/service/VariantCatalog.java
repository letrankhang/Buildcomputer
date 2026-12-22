package com.buildpc.product.service;

import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.buildpc.catalog.dto.CategoryNode;
import com.buildpc.catalog.service.CategoryService;
import com.buildpc.common.web.PageResponse;
import com.buildpc.product.dto.VariantInfo;
import com.buildpc.product.dto.VariantOffer;
import com.buildpc.product.entity.ProductVariant;
import com.buildpc.product.repository.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VariantCatalog {

    private final ProductVariantRepository variants;
    private final ProductImageService images;
    private final CategoryService categories;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<VariantInfo> search(String text, Collection<Long> onlyIds, int page, int size) {
        var pattern = "%" + text.strip().toLowerCase(Locale.ROOT).replaceAll("([\\\\%_])", "\\\\$1") + "%";
        var found = variants.search(pattern, onlyIds == null, onlyIds == null ? List.of() : onlyIds,
                PageRequest.of(page, size, Sort.by("sku")));
        return new PageResponse<>(found.map(VariantCatalog::toInfo).getContent(), page, size,
                found.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Map<Long, VariantInfo> describe(Collection<Long> ids) {
        return variants.findByIdIn(ids).stream().map(VariantCatalog::toInfo)
                .collect(Collectors.toMap(VariantInfo::id, Function.identity()));
    }

    @Transactional(readOnly = true)
    public Map<Long, VariantOffer> offers(Collection<Long> ids) {
        var found = variants.findByIdIn(ids);
        var visible = categories.tree().stream()
                .flatMap(root -> Stream.concat(Stream.of(root), root.children().stream())).map(CategoryNode::id)
                .collect(Collectors.toSet());
        var pictures = images.firstOf(found.stream().map(variant -> variant.getProduct().getId()).toList());
        var now = clock.instant();
        return found.stream().map(variant -> {
            var product = variant.getProduct();
            var onSale = variant.isActive() && product.isActive() && visible.contains(product.getCategoryId());
            return new VariantOffer(variant.getId(), variant.getSku(), fullName(variant), product.getSlug(),
                    pictures.get(product.getId()), variant.priceAt(now), variant.getListPrice(),
                    product.getWarrantyMonths(), onSale);
        }).collect(Collectors.toMap(VariantOffer::variantId, Function.identity()));
    }

    private static String fullName(ProductVariant variant) {
        var product = variant.getProduct().getName();
        return variant.getName().isEmpty() ? product : product + ", " + variant.getName();
    }

    private static VariantInfo toInfo(ProductVariant variant) {
        var product = variant.getProduct();
        return new VariantInfo(variant.getId(), variant.getSku(), fullName(variant), product.getWarrantyMonths(),
                variant.isComingSoon());
    }
}
