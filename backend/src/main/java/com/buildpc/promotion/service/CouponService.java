package com.buildpc.promotion.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import com.buildpc.catalog.dto.CategoryResponse;
import com.buildpc.catalog.service.CategoryService;
import com.buildpc.common.security.Actor;
import com.buildpc.product.service.VariantCatalog;
import com.buildpc.promotion.dto.CouponRequest;
import com.buildpc.promotion.dto.CouponResponse;
import com.buildpc.promotion.dto.CouponScope;
import com.buildpc.promotion.repository.CouponStore;
import com.buildpc.promotion.repository.CouponStore.Coupon;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CouponService {

    private static final String KIND = "COUPON";

    private final CouponStore coupons;
    private final PromotionBook book;
    private final VariantCatalog catalog;
    private final CategoryService categories;

    @Transactional(readOnly = true)
    public List<CouponResponse> all() {
        var all = coupons.all();
        var skus = catalog.describe(all.stream().filter(coupon -> coupon.scope() == CouponScope.PRODUCT)
                .flatMap(coupon -> coupon.targetIds().stream()).collect(Collectors.toSet()));
        var slugs = categories.all().stream().collect(Collectors.toMap(CategoryResponse::id, CategoryResponse::slug));
        return all.stream().map(coupon -> new CouponResponse(coupon.id(), coupon.schedule(), coupon.code(),
                coupon.percent(), coupon.amount(), coupon.maxDiscount(), coupon.minOrder(), coupon.scope(),
                coupon.targetIds().stream().map(id -> coupon.scope() == CouponScope.PRODUCT ? skus.get(id).sku()
                        : slugs.get(id)).filter(Objects::nonNull).toList(),
                coupon.totalUses(), coupon.usesPerCustomer(), coupon.used())).toList();
    }

    @Transactional
    public void save(Actor actor, Long id, CouponRequest request) {
        if ((request.percent() == null) == (request.amount() == null)) {
            throw PromotionException.invalid("percent", "Nhập phần trăm giảm hoặc số tiền giảm");
        }
        var targets = targets(request);
        if (targets.isEmpty() && request.scope() != CouponScope.ORDER) {
            throw PromotionException.invalid("targets", "Nhập ít nhất một sản phẩm hoặc danh mục");
        }
        var saved = book.save(actor, id, KIND, request.schedule(), facts(request));
        var used = coupons.all().stream().filter(coupon -> coupon.id() == saved).mapToInt(Coupon::used).sum();
        if (request.totalUses() != null && request.totalUses() < used) {
            throw PromotionException.invalid("totalUses", "Mã đã dùng " + used + " lượt");
        }
        try {
            coupons.save(saved, request, targets);
        } catch (DuplicateKeyException e) {
            throw PromotionException.conflict("COUPON_EXISTS", "Mã này đã có. Hãy chọn mã khác");
        }
    }

    private static Map<String, Object> facts(CouponRequest request) {
        var facts = new HashMap<String, Object>();
        facts.put("code", request.code());
        facts.put("percent", request.percent());
        facts.put("amount", request.amount());
        facts.put("maxDiscount", request.maxDiscount());
        facts.put("minOrder", request.minOrder());
        facts.put("scope", request.scope());
        facts.put("targets", request.targets());
        facts.put("totalUses", request.totalUses());
        facts.put("usesPerCustomer", request.usesPerCustomer());
        return facts;
    }

    private List<Long> targets(CouponRequest request) {
        return switch (request.scope()) {
            case ORDER -> List.of();
            case PRODUCT -> request.targets().stream().map(sku -> book.variant("targets", sku).id()).toList();
            case CATEGORY -> request.targets().stream().map(slug -> categories.all().stream()
                    .filter(category -> category.slug().equals(slug)).findFirst().map(CategoryResponse::id)
                    .orElseThrow(() -> PromotionException.invalid("targets", "Không có danh mục " + slug))).toList();
        };
    }
}
