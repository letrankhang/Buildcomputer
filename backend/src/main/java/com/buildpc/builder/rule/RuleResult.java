package com.buildpc.builder.rule;

import com.buildpc.builder.dto.RuleLevel;

public record RuleResult(RuleLevel level, String message) {

    static RuleResult pass() {
        return new RuleResult(RuleLevel.PASS, "");
    }

    static RuleResult skipped() {
        return new RuleResult(RuleLevel.SKIPPED, "");
    }

    static RuleResult unknown(Part part) {
        return new RuleResult(RuleLevel.UNKNOWN,
                "%s: chưa đủ dữ liệu, cần nhân viên xác nhận".formatted(part.name()));
    }

    static RuleResult warning(String message, Object... values) {
        return new RuleResult(RuleLevel.WARNING, message.formatted(values));
    }

    static RuleResult error(String message, Object... values) {
        return new RuleResult(RuleLevel.ERROR, message.formatted(values));
    }
}
