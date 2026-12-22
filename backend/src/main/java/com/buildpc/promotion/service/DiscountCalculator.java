package com.buildpc.promotion.service;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import com.buildpc.promotion.dto.Discount;
import com.buildpc.promotion.dto.Discounts;
import com.buildpc.promotion.dto.Goods;
import com.buildpc.promotion.repository.ComboStore.Combo;
import com.buildpc.promotion.repository.CouponStore.Coupon;

final class DiscountCalculator {

    private final Map<Long, Goods> goods;
    private final Map<Long, Long> byVariant = new HashMap<>();
    private final List<Discount> all = new ArrayList<>();

    DiscountCalculator(List<Goods> goods) {
        this.goods = goods.stream().collect(Collectors.toMap(Goods::variantId, Function.identity(),
                (first, second) -> first, LinkedHashMap::new));
    }

    // Why: a product already counted in one combo cannot make another one cheaper.
    void combos(List<Combo> combos) {
        var left = new HashMap<Long, Integer>();
        goods.forEach((id, line) -> left.put(id, line.quantity()));
        for (var combo : combos) {
            var sets = combo.parts().entrySet().stream()
                    .mapToInt(part -> left.getOrDefault(part.getKey(), 0) / part.getValue()).min().orElse(0);
            if (sets > 0) {
                var worth = new LinkedHashMap<Long, Long>();
                combo.parts().forEach((id, quantity) -> {
                    left.merge(id, -sets * quantity, Integer::sum);
                    worth.put(id, goods.get(id).unitPrice() * quantity * sets);
                });
                share("Combo " + combo.schedule().name(), combo.discount() * sets, worth);
            }
        }
    }

    long netTotal() {
        return net(id -> true).values().stream().mapToLong(Long::longValue).sum();
    }

    void coupon(Coupon coupon, Predicate<Goods> eligible) {
        var worth = net(id -> eligible.test(goods.get(id)));
        var base = worth.values().stream().mapToLong(Long::longValue).sum();
        var amount = coupon.percent() == null ? coupon.amount() : base * coupon.percent() / 100;
        share("Mã " + coupon.code(),
                coupon.maxDiscount() == null ? amount : Math.min(amount, coupon.maxDiscount()), worth);
    }

    Discounts result(String couponProblem) {
        return new Discounts(List.copyOf(all), Map.copyOf(byVariant), couponProblem);
    }

    private Map<Long, Long> net(Predicate<Long> which) {
        var net = new LinkedHashMap<Long, Long>();
        goods.keySet().stream().filter(which).forEach(id -> net.put(id,
                goods.get(id).unitPrice() * goods.get(id).quantity() - byVariant.getOrDefault(id, 0L)));
        return net;
    }

    private void share(String name, long wanted, Map<Long, Long> worth) {
        var total = worth.values().stream().mapToLong(Long::longValue).sum();
        var amount = Math.min(wanted, total);
        if (amount <= 0) {
            return;
        }
        var shares = new LinkedHashMap<Long, Long>();
        worth.forEach((id, value) -> shares.put(id, BigInteger.valueOf(amount).multiply(BigInteger.valueOf(value))
                .divide(BigInteger.valueOf(total)).longValueExact()));
        var rest = amount - shares.values().stream().mapToLong(Long::longValue).sum();
        for (var id : shares.keySet()) {
            var extra = Math.min(rest, worth.get(id) - shares.get(id));
            shares.merge(id, extra, Long::sum);
            rest -= extra;
        }
        shares.forEach((id, share) -> byVariant.merge(id, share, Long::sum));
        all.add(new Discount(name, amount));
    }
}
