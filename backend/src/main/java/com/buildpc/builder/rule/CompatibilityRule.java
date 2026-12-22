package com.buildpc.builder.rule;

import java.util.List;

import com.buildpc.builder.dto.Slot;

public interface CompatibilityRule {

    String code();

    List<Slot> slots();

    RuleResult check(PcBuild build);

    // Why: a rule about the whole build says nothing about whether one more part fits.
    default boolean comparesParts() {
        return true;
    }
}
