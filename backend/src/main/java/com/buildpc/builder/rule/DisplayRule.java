package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class DisplayRule extends PartsRule {

    DisplayRule() {
        super("TT-15", Map.of(Slot.CPU, List.of("has_igpu")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        return build.only(Slot.CPU).is("has_igpu") || !build.lacks(Slot.GPU) ? RuleResult.pass()
                : RuleResult.error("CPU không có đồ họa tích hợp, cần thêm card đồ họa để xuất hình");
    }

    @Override
    public boolean comparesParts() {
        return false;
    }
}
