package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class RamSizeRule extends PartsRule {

    RamSizeRule() {
        super("TT-04", Map.of(Slot.RAM, List.of("modules", "capacity_gb"), Slot.MAINBOARD, List.of("ram_slots", "max_ram_gb")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        var board = build.only(Slot.MAINBOARD);
        var modules = total(build, "modules");
        if (modules > board.number("ram_slots")) {
            return RuleResult.error("Có %.0f thanh RAM, Mainboard chỉ có %s khe", modules, board.shown("ram_slots"));
        }
        var capacity = total(build, "capacity_gb");
        return capacity <= board.number("max_ram_gb") ? RuleResult.pass()
                : RuleResult.error("Tổng %.0fGB RAM, Mainboard nhận tối đa %sGB", capacity, board.shown("max_ram_gb"));
    }

    private static double total(PcBuild build, String spec) {
        return build.all(Slot.RAM).stream().mapToDouble(ram -> ram.number(spec) * ram.quantity()).sum();
    }
}
