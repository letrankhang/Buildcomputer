package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class CoolerSizeRule extends PartsRule {

    CoolerSizeRule() {
        super("TT-07", Map.of(Slot.COOLER, List.of("kind"), Slot.CASE, List.of("max_cooler_height_mm", "has_radiator_mount")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        var cooler = build.only(Slot.COOLER);
        var box = build.only(Slot.CASE);
        return "Khí".equals(cooler.text("kind")) ? air(cooler, box) : water(cooler, box);
    }

    private static RuleResult air(Part cooler, Part box) {
        if (!cooler.has("height_mm")) {
            return RuleResult.unknown(cooler);
        }
        return cooler.number("height_mm") <= box.number("max_cooler_height_mm") ? RuleResult.pass()
                : RuleResult.error("Tản nhiệt cao %smm, vỏ máy nhận tối đa %smm", cooler.shown("height_mm"),
                        box.shown("max_cooler_height_mm"));
    }

    private static RuleResult water(Part cooler, Part box) {
        if (!box.is("has_radiator_mount")) {
            return RuleResult.error("Vỏ máy không lắp được két nước");
        }
        if (!cooler.has("radiator")) {
            return RuleResult.unknown(cooler);
        }
        if (!box.has("supported_radiators")) {
            return RuleResult.unknown(box);
        }
        return box.lists("supported_radiators", cooler.text("radiator")) ? RuleResult.pass()
                : RuleResult.error("Vỏ máy không lắp được két nước %s", cooler.text("radiator"));
    }
}
