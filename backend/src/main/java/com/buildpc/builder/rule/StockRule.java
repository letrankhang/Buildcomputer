package com.buildpc.builder.rule;

import java.util.List;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class StockRule implements CompatibilityRule {

    @Override
    public String code() {
        return "TT-16";
    }

    @Override
    public List<Slot> slots() {
        return List.of(Slot.values());
    }

    @Override
    public boolean comparesParts() {
        return false;
    }

    @Override
    public RuleResult check(PcBuild build) {
        var problems = build.parts().values().stream().flatMap(List::stream)
                .filter(part -> !part.onSale() || part.available() < part.quantity()).map(StockRule::describe).toList();
        return problems.isEmpty() ? RuleResult.pass() : RuleResult.error("%s", String.join(". ", problems));
    }

    private static String describe(Part part) {
        if (!part.onSale()) {
            return part.name() + " không còn bán";
        }
        return part.available() == 0 ? part.name() + " đã hết hàng"
                : "%s chỉ còn %d sản phẩm".formatted(part.name(), part.available());
    }
}
