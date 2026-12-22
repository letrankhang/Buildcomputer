package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class BoardSizeRule extends PartsRule {

    BoardSizeRule() {
        super("TT-08", Map.of(Slot.MAINBOARD, List.of("board_size"), Slot.CASE, List.of("supported_board_sizes")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        var size = build.only(Slot.MAINBOARD).text("board_size");
        return build.only(Slot.CASE).lists("supported_board_sizes", size) ? RuleResult.pass()
                : RuleResult.error("Vỏ máy không lắp được Mainboard cỡ %s", size);
    }
}
