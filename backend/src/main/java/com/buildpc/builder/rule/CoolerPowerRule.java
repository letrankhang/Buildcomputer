package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class CoolerPowerRule extends PartsRule {

    CoolerPowerRule() {
        super("TT-06", Map.of(Slot.COOLER, List.of("max_tdp_w"), Slot.CPU, List.of("tdp_w")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        var cooler = build.only(Slot.COOLER);
        var cpu = build.only(Slot.CPU);
        return cooler.number("max_tdp_w") >= cpu.number("tdp_w") ? RuleResult.pass()
                : RuleResult.warning("Tản nhiệt chịu được %sW, CPU tiêu thụ %sW", cooler.shown("max_tdp_w"),
                        cpu.shown("tdp_w"));
    }
}
