package dev.jotaeme.eventbank.account;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "dev.jotaeme.eventbank.account", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String BASE = "dev.jotaeme.eventbank.account";

    @ArchTest
    static final ArchRule coreDoesNotDependOnOuterLayers = noClasses()
            .that().resideInAnyPackage(BASE + ".application..", BASE + ".domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    BASE + ".infrastructure..",
                    BASE + ".api..",
                    "org.springframework.data..")
            .because("the core defines ports, and the outer layers depend on it");
}
