package com.buildpc.builder.rule;

import java.util.List;
import java.util.Map;

import com.buildpc.builder.dto.Slot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
abstract class PartsRule implements CompatibilityRule {

    private final String code;
    private final Map<Slot, List<String>> needs;

    protected abstract RuleResult compare(PcBuild build);

    @Override
    public String code() {
        return code;
    }

    @Override
    public List<Slot> slots() {
        return needs.keySet().stream().sorted().toList();
    }

    @Override
    public RuleResult check(PcBuild build) {
        if (needs.keySet().stream().anyMatch(build::lacks)) {
            return RuleResult.skipped();
        }
        return needs.keySet().stream().sorted().flatMap(slot -> build.all(slot).stream()
                        .filter(part -> !needs.get(slot).stream().allMatch(part::has)))
                .findFirst().map(RuleResult::unknown).orElseGet(() -> compare(build));
    }
}
