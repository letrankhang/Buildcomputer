package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class GpuPowerRule extends PartsRule {

    GpuPowerRule() {
        super("TT-12", Map.of(Slot.GPU, List.of("power_6pin", "power_8pin", "power_16pin"), Slot.PSU, List.of("power_6pin", "power_8pin", "power_16pin")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        var gpu = build.only(Slot.GPU);
        var psu = build.only(Slot.PSU);
        var spare8 = psu.number("power_8pin") - gpu.number("power_8pin");
        // Why: a 6+2 connector also fits a 6-pin socket.
        var enough = spare8 >= 0 && psu.number("power_6pin") + spare8 >= gpu.number("power_6pin")
                && psu.number("power_16pin") >= gpu.number("power_16pin");
        return enough ? RuleResult.pass()
                : RuleResult.error("Nguồn không đủ đầu cấp cho card đồ họa, card cần: %s", needs(gpu));
    }

    private static String needs(Part gpu) {
        return Stream.of("6", "8", "16").filter(pins -> gpu.number("power_" + pins + "pin") > 0)
                .map(pins -> gpu.shown("power_" + pins + "pin") + " đầu " + pins + " chân")
                .collect(Collectors.joining(", "));
    }
}
