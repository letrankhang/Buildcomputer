package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class PsuPowerRule extends PartsRule {

    PsuPowerRule() {
        super("TT-14", Map.of(Slot.PSU, List.of("power_w"), Slot.CPU, List.of("tdp_w")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        if (!build.lacks(Slot.GPU)) {
            var gpu = build.only(Slot.GPU);
            if (!gpu.has("tdp_w") || !gpu.has("recommended_psu_w")) {
                return RuleResult.unknown(gpu);
            }
        }
        var psu = build.only(Slot.PSU);
        var power = PowerEstimate.of(build);
        if (psu.number("power_w") < power.estimated()) {
            return RuleResult.error("Nguồn %sW thấp hơn mức tiêu thụ ước tính %dW", psu.shown("power_w"),
                    power.estimated());
        }
        return psu.number("power_w") >= power.recommended() ? RuleResult.pass()
                : RuleResult.warning("Nguồn %sW thấp hơn mức khuyến nghị %dW", psu.shown("power_w"), power.recommended());
    }

    @Override
    public List<Slot> slots() {
        return List.of(Slot.CPU, Slot.GPU, Slot.PSU);
    }
}
