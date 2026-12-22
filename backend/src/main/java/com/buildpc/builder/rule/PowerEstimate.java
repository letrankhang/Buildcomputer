package com.buildpc.builder.rule;

import com.buildpc.builder.dto.Slot;

public record PowerEstimate(int estimated, int recommended) {

    private static final int OTHER_PARTS = 60;
    private static final int STEP = 50;

    public static PowerEstimate of(PcBuild build) {
        if (build.lacks(Slot.CPU) && build.lacks(Slot.GPU)) {
            return new PowerEstimate(0, 0);
        }
        var estimated = watts(build, Slot.CPU, "tdp_w") + watts(build, Slot.GPU, "tdp_w") + OTHER_PARTS;
        // Why: 1.3 times the estimate, rounded up to a size that is sold, without fractions.
        var recommended = Math.ceilDiv(estimated * 13, 10 * STEP) * STEP;
        return new PowerEstimate(estimated, Math.max(recommended, watts(build, Slot.GPU, "recommended_psu_w")));
    }

    private static int watts(PcBuild build, Slot slot, String spec) {
        return build.lacks(slot) || !build.only(slot).has(spec) ? 0 : (int) Math.ceil(build.only(slot).number(spec));
    }
}
