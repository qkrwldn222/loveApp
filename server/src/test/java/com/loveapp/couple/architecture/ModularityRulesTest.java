package com.loveapp.couple.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * CLAUDE.md 백엔드 아키텍처 규칙을 코드로 강제한다.
 * 1) 타 모듈의 repository(domain) 직접 접근 금지 — port를 통해서만
 * 2) 계층 의존 방향: domain → (없음), application → domain, presentation → application
 */
class ModularityRulesTest {

    private static final String BASE = "com.loveapp.couple";
    private static final String[] MODULES = {"user", "couple", "connection", "notification", "media", "memory", "film", "date", "question", "archive", "billing", "entitlement", "adreward"};

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(BASE);
    }

    @Test
    @DisplayName("다른 모듈의 domain(repository 포함)을 직접 참조할 수 없다")
    void noCrossModuleDomainAccess() {
        for (String module : MODULES) {
            noClasses()
                    .that().resideOutsideOfPackages(BASE + "." + module + "..", BASE + ".devsupport..")
                    .should().dependOnClassesThat()
                    .resideInAPackage(BASE + "." + module + ".domain..")
                    .because(module + " 모듈의 domain은 해당 모듈의 application port를 통해서만 접근한다")
                    .check(classes);
        }
    }

    @Test
    @DisplayName("다른 모듈의 infrastructure(MyBatis mapper 포함)를 직접 참조할 수 없다")
    void noCrossModuleInfrastructureAccess() {
        for (String module : MODULES) {
            noClasses()
                    .that().resideOutsideOfPackages(BASE + "." + module + "..")
                    .should().dependOnClassesThat()
                    .resideInAPackage(BASE + "." + module + ".infrastructure..")
                    .check(classes);
        }
    }

    @Test
    @DisplayName("domain은 application/presentation/infrastructure에 의존하지 않는다")
    void domainDependsOnNothingAbove() {
        noClasses()
                .that().resideInAPackage(BASE + "..domain..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(BASE + "..application..", BASE + "..presentation..", BASE + "..infrastructure..")
                .check(classes);
    }

    @Test
    @DisplayName("application은 presentation에 의존하지 않는다")
    void applicationDoesNotDependOnPresentation() {
        noClasses()
                .that().resideInAPackage(BASE + "..application..")
                .should().dependOnClassesThat()
                .resideInAPackage(BASE + "..presentation..")
                .check(classes);
    }
}
