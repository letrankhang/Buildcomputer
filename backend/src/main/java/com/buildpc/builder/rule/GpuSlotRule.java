package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class GpuSlotRule extends PartsRule {

    GpuSlotRule() {
        super("TT-11", Map.of(Slot.GPU, List.of(), Slot.MAINBOARD, List.of("pcie_x16_slots")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        return build.only(Slot.MAINBOARD).number("pcie_x16_slots") >= 1 ? RuleResult.pass()
                : RuleResult.error("Mainboard không có khe PCIe x16 cho card đồ họa");
    }
}
