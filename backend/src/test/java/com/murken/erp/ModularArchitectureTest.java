package com.murken.erp;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.Entity;
import jakarta.persistence.PersistenceContext;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

class ModularArchitectureTest {

    private static final String BASE_PACKAGE = "com.murken.erp";
    private static final Set<String> MODULES = Set.of(
            "insumos",
            "cervezas",
            "compras",
            "ventas",
            "recetas",
            "produccion",
            "barriles",
            "stock",
            "kardex",
            "alertas",
            "dashboard"
    );

    private static JavaClasses importedClasses;

    @BeforeAll
    static void importClasses() {
        importedClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(BASE_PACKAGE);
    }

    @Test
    void modulesShouldBeFreeOfCycles() {
        ArchRule rule = slices()
                .matching(BASE_PACKAGE + ".(*)..")
                .should().beFreeOfCycles();
        rule.check(importedClasses);
    }

    @Test
    void noModuleShouldDependOnAnotherModuleRepositoryOrEntity() {
        ArchCondition<JavaClass> notAccessForeignInternals = new ArchCondition<>(
                "not depend on repository classes or @Entity classes of another module"
        ) {
            @Override
            public void check(JavaClass source, ConditionEvents events) {
                String sourceMod = extractModule(source.getPackageName());
                if (sourceMod == null) {
                    return;
                }
                source.getDirectDependenciesFromSelf().forEach(dep -> {
                    JavaClass target = dep.getTargetClass();
                    String targetMod = extractModule(target.getPackageName());
                    if (targetMod == null || targetMod.equals(sourceMod)) {
                        return;
                    }
                    boolean isRepository = target.getPackageName().contains(".repository");
                    boolean isEntity = target.isAnnotatedWith(Entity.class);
                    if (isRepository || isEntity) {
                        String kind = isRepository ? "repository" : "@Entity";
                        String message = String.format(
                                "Module '%s' (%s) depends on %s '%s' of module '%s'",
                                sourceMod, source.getName(), kind, target.getName(), targetMod
                        );
                        events.add(SimpleConditionEvent.violated(source, message));
                    }
                });
            }
        };

        ArchRule rule = classes()
                .that().resideInAPackage(BASE_PACKAGE + "..")
                .should(notAccessForeignInternals);
        rule.check(importedClasses);
    }

    @Test
    void servicesAndComponentsShouldNotUseFieldInjection() {
        ArchRule rule = fields()
                .that().areDeclaredInClassesThat().resideInAPackage(BASE_PACKAGE + "..")
                .should().notBeAnnotatedWith(Autowired.class)
                .andShould().notBeAnnotatedWith(PersistenceContext.class);
        rule.check(importedClasses);
    }

    private static String extractModule(String packageName) {
        String prefix = BASE_PACKAGE + ".";
        if (!packageName.startsWith(prefix)) {
            return null;
        }
        String rest = packageName.substring(prefix.length());
        int dot = rest.indexOf('.');
        String top = dot >= 0 ? rest.substring(0, dot) : rest;
        return MODULES.contains(top) ? top : null;
    }
}
