package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class PsuSizeRule extends PartsRule {

    PsuSizeRule() {
        super("TT-13", Map.of(Slot.PSU, List.of("psu_size"), Slot.CASE, List.of("supported_psu_sizes")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        var size = build.only(Slot.PSU).text("psu_size");
        return build.only(Slot.CASE).lists("supported_psu_sizes", size) ? RuleResult.pass()
                : RuleResult.error("Vỏ máy không lắp được nguồn cỡ %s", size);
    }
}
