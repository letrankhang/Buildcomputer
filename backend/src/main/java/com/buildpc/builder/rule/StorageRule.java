package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import org.springframework.stereotype.Component;

@Component
class StorageRule extends PartsRule {

    private record Kind(String name, int drives, String spec) {
    }

    StorageRule() {
        super("TT-10", Map.of(Slot.STORAGE, List.of("interface"), Slot.MAINBOARD, List.of("m2_nvme_slots", "m2_sata_slots", "sata_ports")));
    }

    @Override
    protected RuleResult compare(PcBuild build) {
        var board = build.only(Slot.MAINBOARD);
        var nvme = count(build, "M.2 NVMe");
        var m2Sata = count(build, "M.2 SATA");
        for (var kind : List.of(new Kind("M.2 NVMe", nvme, "m2_nvme_slots"), new Kind("M.2 SATA", m2Sata, "m2_sata_slots"),
                new Kind("SATA", count(build, "SATA"), "sata_ports"))) {
            if (kind.drives() > board.number(kind.spec())) {
                return RuleResult.error("Có %d ổ %s, Mainboard chỉ nhận %s", kind.drives(), kind.name(),
                        board.shown(kind.spec()));
            }
        }
        // Why: one M.2 slot may take both kinds and is then counted twice.
        return nvme + m2Sata <= Math.max(board.number("m2_nvme_slots"), board.number("m2_sata_slots")) ? RuleResult.pass()
                : RuleResult.warning("Các ổ M.2 có thể phải dùng chung khe, cần nhân viên xác nhận");
    }

    private static int count(PcBuild build, String kind) {
        return build.all(Slot.STORAGE).stream().filter(drive -> kind.equals(drive.text("interface")))
                .mapToInt(Part::quantity).sum();
    }
}
