package com.buildpc.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Proves each rule really catches the mistake it is meant for. */
class ArchitectureRulesSelfTest {

    private static ArrayList<Integer> violatedRules(String fixture) {
        var root = "archfixture." + fixture;
        var classes = new ClassFileImporter().importPackages(root);
        assertThat(classes).isNotEmpty();
        var rules = ArchitectureRules.all(root);
        assertThat(rules).hasSize(4);
        var violated = new ArrayList<Integer>();
        for (int i = 0; i < rules.size(); i++) {
            if (rules.get(i).evaluate(classes).hasViolation()) {
                violated.add(i + 1);
            }
        }
        return violated;
    }

    @Test
    void good_code_passes_every_rule() {
        assertThat(violatedRules("good")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"shortcut,1", "upward,1", "leak,2", "cross,3", "crossentity,3", "cycle,4"})
    void bad_code_breaks_exactly_its_rule(String fixture, int rule) {
        assertThat(violatedRules(fixture)).containsExactly(rule);
    }
}
