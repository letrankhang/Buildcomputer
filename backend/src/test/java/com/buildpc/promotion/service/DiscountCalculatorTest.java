package com.buildpc.promotion.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.LongStream;

import com.buildpc.promotion.dto.CouponScope;
import com.buildpc.promotion.dto.Discount;
import com.buildpc.promotion.dto.Goods;
import com.buildpc.promotion.dto.Schedule;
import com.buildpc.promotion.repository.ComboStore.Combo;
import com.buildpc.promotion.repository.CouponStore.Coupon;
import org.junit.jupiter.api.Test;

class DiscountCalculatorTest {

    private static final Schedule ALWAYS = new Schedule("A", Instant.EPOCH, Instant.MAX, true);

    @Test
    void a_product_counts_in_one_combo_only() {
        var calculator = new DiscountCalculator(List.of(new Goods(1, 1, 100, 3), new Goods(2, 1, 50, 2),
                new Goods(3, 1, 10, 1)));
        calculator.combos(List.of(new Combo(1, ALWAYS, 30, Map.of(1L, 1, 2L, 1)),
                new Combo(2, ALWAYS, 20, Map.of(2L, 1, 3L, 1))));
        var result = calculator.result(null);
        assertThat(result.all()).containsExactly(new Discount("Combo A", 60L));
        assertThat(result.byVariant()).isEqualTo(Map.of(1L, 40L, 2L, 20L));
    }

    @Test
    void shares_always_add_up_and_never_exceed_a_line() {
        var random = new Random(16);
        for (var round = 0; round < 2_000; round++) {
            var goods = LongStream.rangeClosed(1, 1 + random.nextInt(6)).mapToObj(id ->
                    new Goods(id, 1, 1 + random.nextLong(100_000_000_000L), 1 + random.nextInt(99))).toList();
            var calculator = new DiscountCalculator(goods);
            calculator.combos(List.of(new Combo(1, ALWAYS, 1 + random.nextLong(200_000_000_000L), Map.of(1L, 1))));
            calculator.coupon(random.nextBoolean() ? coupon(1 + random.nextInt(100), null)
                    : coupon(null, 1 + random.nextLong(100_000_000_000L)), line -> line.variantId() % 2 == 1);
            var result = calculator.result(null);
            assertThat(result.byVariant().values().stream().mapToLong(Long::longValue).sum())
                    .isEqualTo(result.total());
            assertThat(goods).allSatisfy(line -> assertThat(result.byVariant().getOrDefault(line.variantId(), 0L))
                    .isBetween(0L, line.unitPrice() * line.quantity()));
        }
    }

    private static Coupon coupon(Integer percent, Long amount) {
        return new Coupon(1, ALWAYS, "X", percent, amount, null, 0, CouponScope.ORDER, List.of(), null, null, 0);
    }
}
