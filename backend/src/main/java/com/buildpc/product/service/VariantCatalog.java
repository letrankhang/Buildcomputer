package com.buildpc.product.service;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.buildpc.common.web.PageResponse;
import com.buildpc.product.dto.VariantInfo;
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

    private static VariantInfo toInfo(ProductVariant variant) {
        var product = variant.getProduct();
        var name = variant.getName().isEmpty() ? product.getName() : product.getName() + ", " + variant.getName();
        return new VariantInfo(variant.getId(), variant.getSku(), name, product.getWarrantyMonths(),
                variant.isComingSoon());
    }
}
