package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class CpuSocketRule extends PartsRule {

    CpuSocketRule() {
        super("TT-01", Map.of(Slot.CPU, List.of("socket"), Slot.MAINBOARD, List.of("socket")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        var cpu = build.only(Slot.CPU).text("socket");
        var board = build.only(Slot.MAINBOARD).text("socket");
        return cpu.equals(board) ? RuleResult.pass()
                : RuleResult.error("CPU dùng socket %s, Mainboard dùng %s", cpu, board);
    }
}
