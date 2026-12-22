package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class RamTypeRule extends PartsRule {

    RamTypeRule() {
        super("TT-03", Map.of(Slot.RAM, List.of("ddr", "form"), Slot.MAINBOARD, List.of("ddr")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        var board = build.only(Slot.MAINBOARD).text("ddr");
        for (var ram : build.all(Slot.RAM)) {
            if (!"PC".equals(ram.text("form"))) {
                return RuleResult.error("%s là RAM dành cho Laptop", ram.name());
            }
            if (!board.equals(ram.text("ddr"))) {
                return RuleResult.error("RAM là %s, Mainboard dùng %s", ram.text("ddr"), board);
            }
        }
        return RuleResult.pass();
    }
}
