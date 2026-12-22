package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class CpuSeriesRule extends PartsRule {

    CpuSeriesRule() {
        super("TT-02", Map.of(Slot.CPU, List.of("cpu_series"), Slot.MAINBOARD, List.of("supported_cpu_series")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        var series = build.only(Slot.CPU).text("cpu_series");
        var board = build.only(Slot.MAINBOARD);
        if (board.has("bios_update_series") && board.lists("bios_update_series", series)) {
            var version = board.has("min_bios") ? " bản " + board.text("min_bios") + " trở lên" : " mới hơn";
            return RuleResult.warning("Mainboard cần BIOS%s để chạy CPU %s", version, series);
        }
        return board.lists("supported_cpu_series", series) ? RuleResult.pass()
                : RuleResult.error("Mainboard không hỗ trợ CPU %s", series);
    }
}
