package com.buildpc.product.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import com.buildpc.audit.service.AuditService;
import com.buildpc.audit.service.AuditTarget;
import com.buildpc.catalog.service.SpecService;
import com.buildpc.common.exception.FieldErrorItem;
import com.buildpc.common.pages.PageRefresh;
import com.buildpc.common.security.Actor;
import com.buildpc.product.dto.VariantRequest;
import com.buildpc.product.dto.VariantResponse;
import com.buildpc.product.entity.ProductVariant;
import com.buildpc.product.repository.ProductRepository;
import com.buildpc.product.repository.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VariantService {

    private record Price(long listPrice, Long salePrice, Instant saleFrom, Instant saleUntil) {

        static Price of(ProductVariant variant) {
            return new Price(variant.getListPrice(), variant.getSalePrice(), variant.getSaleFrom(),
                    variant.getSaleUntil());
        }
    }

    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final SpecService specs;
    private final SearchTexts searchTexts;
    private final PageRefresh pages;
    private final AuditService audit;
    private final Clock clock;

    @Transactional
    public VariantResponse create(Actor actor, long productId, VariantRequest request) {
        var variant = new ProductVariant();
        variant.setProduct(products.lockById(productId).orElseThrow(ProductService::missing));
        return save(actor, variant, request);
    }

    @Transactional
    public VariantResponse update(Actor actor, long id, VariantRequest request) {
        var variant = find(id);
        if (!Objects.equals(request.version(), variant.getVersion())) {
            throw new ObjectOptimisticLockingFailureException(ProductVariant.class, id);
        }
        return save(actor, variant, request);
    }

    @Transactional
    public void delete(long id) {
        var variant = find(id);
        requireOtherOnSale(variant);
        variants.delete(variant);
        try {
            variants.flush();
            pages.afterCommit();
        } catch (DataIntegrityViolationException e) {
            throw ProductException.conflict("VARIANT_IN_USE", "Biến thể đã phát sinh giao dịch. Hãy ẩn thay vì xóa");
        }
    }

    static VariantResponse toResponse(ProductVariant variant, Instant now) {
        return new VariantResponse(variant.getId(), variant.getSku(), variant.getName(), variant.getSpecs(),
                variant.priceAt(now), variant.getListPrice(), variant.getSalePrice(), variant.getSaleFrom(),
                variant.getSaleUntil(), variant.getPosition(), variant.isActive(),
                variant.isComingSoon(), variant.getVersion());
    }

    private VariantResponse save(Actor actor, ProductVariant variant, VariantRequest request) {
        var errors = specs.check(variant.getProduct().getCategoryId(), request.specs()).stream()
                .map(error -> new FieldErrorItem("specs." + error.field(), error.message()))
                .collect(Collectors.toList());
        checkSale(request, errors);
        if (!errors.isEmpty()) {
            throw ProductException.invalid(errors);
        }
        var isNew = variant.getId() == null;
        var sku = request.sku().toUpperCase(Locale.ROOT);
        if (variants.existsBySkuAndIdNot(sku, isNew ? 0 : variant.getId())) {
            throw skuTaken();
        }
        if (!isNew && !request.active()) {
            requireOtherOnSale(variant);
        }
        var before = isNew ? null : Price.of(variant);
        variant.setSku(sku);
        variant.setName(request.name().strip());
        variant.setSpecs(filled(request.specs()));
        variant.changePrice(request.listPrice(), request.salePrice(), request.saleFrom(), request.saleUntil());
        variant.setPosition(request.position());
        variant.setActive(request.active());
        variant.setComingSoon(Boolean.TRUE.equals(request.comingSoon()));
        searchTexts.write(variant);
        pages.afterCommit();
        try {
            variants.saveAndFlush(variant);
        } catch (DataIntegrityViolationException e) {
            throw skuTaken();
        }
        var after = Price.of(variant);
        if (!after.equals(before)) {
            audit.record(actor, "PRICE_CHANGED", new AuditTarget("VARIANT", variant.getId(), sku), before, after);
        }
        return toResponse(variant, clock.instant());
    }

    private static void checkSale(VariantRequest request, List<FieldErrorItem> errors) {
        if (request.salePrice() == null && request.saleFrom() == null && request.saleUntil() == null) {
            return;
        }
        if (request.salePrice() == null) {
            errors.add(new FieldErrorItem("salePrice", "Nhập giá khuyến mãi"));
        } else if (request.salePrice() >= request.listPrice()) {
            errors.add(new FieldErrorItem("salePrice", "Giá khuyến mãi phải nhỏ hơn giá niêm yết"));
        }
        if (request.saleFrom() == null) {
            errors.add(new FieldErrorItem("saleFrom", "Chọn lúc bắt đầu"));
        }
        if (request.saleUntil() == null) {
            errors.add(new FieldErrorItem("saleUntil", "Chọn lúc kết thúc"));
        } else if (request.saleFrom() != null && !request.saleFrom().isBefore(request.saleUntil())) {
            errors.add(new FieldErrorItem("saleUntil", "Lúc kết thúc phải sau lúc bắt đầu"));
        }
    }

    private static Map<String, Object> filled(Map<String, Object> specs) {
        var filled = new LinkedHashMap<String, Object>();
        specs.forEach((code, value) -> {
            var empty = value == null || value.equals("") || value instanceof Collection<?> list && list.isEmpty();
            if (!empty) {
                filled.put(code, value);
            }
        });
        return filled;
    }

    private void requireOtherOnSale(ProductVariant variant) {
        var otherOnSale = variants.findByProductIdOrderByPositionAscIdAsc(variant.getProduct().getId()).stream()
                .anyMatch(other -> other.isActive() && !other.getId().equals(variant.getId()));
        if (variant.getProduct().isActive() && !otherOnSale) {
            throw ProductException.conflict("LAST_VARIANT",
                    "Đây là biến thể cuối cùng đang bán. Hãy ẩn sản phẩm trước");
        }
    }

    // Why: the product is locked first, so two requests cannot take its last two variants off sale.
    private ProductVariant find(long id) {
        var productId = variants.findProductId(id).orElseThrow(() -> ProductException.notFound("biến thể này"));
        products.lockById(productId);
        return variants.findById(id).orElseThrow(() -> ProductException.notFound("biến thể này"));
    }

    private static ProductException skuTaken() {
        return ProductException.conflict("SKU_TAKEN", "Mã SKU này đã được dùng");
    }
}
