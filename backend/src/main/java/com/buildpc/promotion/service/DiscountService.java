package com.buildpc.promotion.service;

import java.text.NumberFormat;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.buildpc.catalog.dto.CategoryResponse;
import com.buildpc.catalog.service.CategoryService;
import com.buildpc.common.pages.PageRefresh;
import com.buildpc.promotion.dto.Discounts;
import com.buildpc.promotion.dto.FlashUse;
import com.buildpc.promotion.dto.Goods;
import com.buildpc.promotion.repository.ComboStore;
import com.buildpc.promotion.repository.CouponStore;
import com.buildpc.promotion.repository.CouponStore.Coupon;
import com.buildpc.promotion.repository.FlashSaleStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DiscountService {

    private final ComboStore combos;
    private final CouponStore coupons;
    private final FlashSaleStore flashSales;
    private final CategoryService categories;
    private final PageRefresh pages;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Discounts ofCombos(List<Goods> goods) {
        var calculator = new DiscountCalculator(goods);
        calculator.combos(combos.running(clock.instant()));
        return calculator.result(null);
    }

    @Transactional(readOnly = true)
    public Discounts of(List<Goods> goods, long userId, String couponCode) {
        var calculator = new DiscountCalculator(goods);
        calculator.combos(combos.running(clock.instant()));
        if (couponCode == null) {
            return calculator.result(null);
        }
        var found = coupons.find(couponCode).filter(this::running);
        if (found.isEmpty()) {
            return calculator.result("Mã giảm giá không đúng hoặc đã hết hạn");
        }
        var coupon = found.get();
        var eligible = eligible(coupon);
        var problem = coupon.totalUses() != null && coupon.used() >= coupon.totalUses() ? "Mã giảm giá đã hết lượt dùng"
                : coupon.usesPerCustomer() != null && coupons.usedBy(coupon.id(), userId) >= coupon.usesPerCustomer()
                ? "Bạn đã dùng hết lượt của mã giảm giá này"
                : goods.stream().noneMatch(eligible) ? "Mã giảm giá không áp dụng cho sản phẩm trong giỏ"
                : calculator.netTotal() < coupon.minOrder()
                ? "Mã giảm giá chỉ dùng cho đơn từ " + NumberFormat.getInstance(Locale.of("vi", "VN"))
                        .format(coupon.minOrder()) + "đ tiền hàng" : null;
        if (problem == null) {
            calculator.coupon(coupon, eligible);
        }
        return calculator.result(problem);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void take(String orderCode, long userId, String couponCode, List<FlashUse> flash) {
        flash.stream().sorted(Comparator.comparing(FlashUse::variantId)).forEach(use -> {
            var left = flashSales.take(use, orderCode).orElseThrow(() -> PromotionException.conflict("PRICE_CHANGED",
                    "Giá Flash Sale vừa hết số lượng. Vui lòng xem lại tổng tiền rồi đặt lại"));
            if (left == 0) {
                pages.afterCommit();
            }
        });
        if (couponCode != null && !coupons.take(coupons.find(couponCode).orElseThrow(), userId, orderCode,
                clock.instant())) {
            throw PromotionException.conflict("COUPON_USED_UP", "Mã giảm giá vừa hết lượt dùng");
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void giveBack(String orderCode) {
        if (flashSales.giveBack(orderCode)) {
            pages.afterCommit();
        }
        coupons.giveBack(orderCode, clock.instant());
    }

    private boolean running(Coupon coupon) {
        var now = clock.instant();
        return coupon.schedule().active() && !now.isBefore(coupon.schedule().startsAt())
                && now.isBefore(coupon.schedule().endsAt());
    }

    private Predicate<Goods> eligible(Coupon coupon) {
        return switch (coupon.scope()) {
            case ORDER -> line -> true;
            case PRODUCT -> line -> coupon.targetIds().contains(line.variantId());
            case CATEGORY -> {
                var ids = categories.all().stream().filter(category -> Stream.of(category.id(), category.parentId())
                        .anyMatch(id -> id != null && coupon.targetIds().contains(id))).map(CategoryResponse::id)
                        .collect(Collectors.toSet());
                yield line -> ids.contains(line.categoryId());
            }
        };
    }
}
