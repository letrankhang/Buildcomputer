package com.buildpc.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import java.util.List;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

/** A module is the first package below the root; layers are packages inside it. */
final class ArchitectureRules {

    private ArchitectureRules() {
    }

    static List<ArchRule> all(String rootPackage) {
        return List.of(
                layers(),
                controllersDoNotUseEntities(),
                modulesKeepTheirDataPrivate(rootPackage),
                modulesHaveNoCycles(rootPackage));
    }

    private static ArchRule layers() {
        return layeredArchitecture().consideringOnlyDependenciesInLayers()
                .withOptionalLayers(true)
                .layer("Controller").definedBy("..controller..")
                .layer("Service").definedBy("..service..")
                .layer("Repository").definedBy("..repository..")
                .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
                .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller")
                .whereLayer("Repository").mayOnlyBeAccessedByLayers("Service")
                .as("calls go Controller -> Service -> Repository");
    }

    private static ArchRule controllersDoNotUseEntities() {
        return noClasses().that().resideInAPackage("..controller..")
                .should().dependOnClassesThat().resideInAPackage("..entity..")
                .allowEmptyShould(true)
                .as("controllers do not use entities");
    }

    private static ArchRule modulesKeepTheirDataPrivate(String rootPackage) {
        return classes().should(notUseDataOfOtherModules(rootPackage))
                .as("modules do not use repositories or entities of other modules");
    }

    private static ArchRule modulesHaveNoCycles(String rootPackage) {
        return slices().matching(rootPackage + ".(*)..").should().beFreeOfCycles()
                .allowEmptyShould(true)
                .as("modules do not depend on each other in cycles");
    }

    private static ArchCondition<JavaClass> notUseDataOfOtherModules(String rootPackage) {
        return new ArchCondition<>("not use repositories or entities of other modules") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                for (var dependency : origin.getDirectDependenciesFromSelf()) {
                    var target = dependency.getTargetClass().getBaseComponentType();
                    var targetModule = module(rootPackage, target);
                    if (targetModule != null && isData(target) && !targetModule.equals(module(rootPackage, origin))) {
                        events.add(SimpleConditionEvent.violated(dependency, dependency.getDescription()));
                    }
                }
            }
        };
    }

    private static boolean isData(JavaClass type) {
        var segments = List.of(type.getPackageName().split("\\."));
        return segments.contains("repository") || segments.contains("entity");
    }

    private static String module(String rootPackage, JavaClass type) {
        var prefix = rootPackage + ".";
        var name = type.getPackageName();
        return name.startsWith(prefix) ? name.substring(prefix.length()).split("\\.")[0] : null;
    }
}
