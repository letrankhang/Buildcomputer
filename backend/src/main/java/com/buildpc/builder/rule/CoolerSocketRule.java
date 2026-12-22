package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class CoolerSocketRule extends PartsRule {

    CoolerSocketRule() {
        super("TT-05", Map.of(Slot.COOLER, List.of("supported_sockets"), Slot.CPU, List.of("socket")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        var socket = build.only(Slot.CPU).text("socket");
        return build.only(Slot.COOLER).lists("supported_sockets", socket) ? RuleResult.pass()
                : RuleResult.error("Tản nhiệt không có ngàm cho socket %s", socket);
    }
}
