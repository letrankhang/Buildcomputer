package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class GpuSizeRule extends PartsRule {

    private static final int TIGHT_MM = 10;

    GpuSizeRule() {
        super("TT-09", Map.of(Slot.GPU, List.of("length_mm", "thickness_slots"), Slot.CASE, List.of("max_gpu_length_mm", "max_gpu_slots")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        var gpu = build.only(Slot.GPU);
        var box = build.only(Slot.CASE);
        var room = box.number("max_gpu_length_mm") - gpu.number("length_mm");
        if (room < 0) {
            return RuleResult.error("Card đồ họa dài %smm, vỏ máy nhận tối đa %smm", gpu.shown("length_mm"),
                    box.shown("max_gpu_length_mm"));
        }
        if (gpu.number("thickness_slots") > box.number("max_gpu_slots")) {
            return RuleResult.error("Card đồ họa dày %s khe, vỏ máy nhận tối đa %s khe", gpu.shown("thickness_slots"),
                    box.shown("max_gpu_slots"));
        }
        return room >= TIGHT_MM ? RuleResult.pass()
                : RuleResult.warning("Card đồ họa chỉ dư dưới %dmm chiều dài trong vỏ máy", TIGHT_MM);
    }
}
