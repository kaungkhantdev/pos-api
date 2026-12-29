package com.astronity.pos;

import com.tngtech.archunit.core.domain.JavaClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;

import java.util.List;


@AnalyzeClasses(packages = "com.astronity.pos", importOptions = ImportOption.DoNotIncludeTests.class)
public class ArchitectureTest {
    private static final String BASE = "com.astronity.pos";

    private static final List<String> FEATURES = List.of("auth", "user", "store", "menu", "table", "order",
            "payment", "kitchen", "customer", "inventory", "report");

//    @ArchTest()
//    static void featureOnlyUseEachOthersPublicPart(JavaClasses classes)
//    {
//        for (String feature : FEATURES)
//        {
//            String pkg = BASE + "." + feature;
//            noClasses()
//                    .that().resideInAPackage(pkg + "..")
//                    .should().dependOnClassesThat().resideInAnyPackage(
//                            pkg + ".entity.."
//                    )
//                    .check(classes);
//        }
//    }
}
//
//package com.astronity.pos;
//
//import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
//import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
//import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
//
//import com.tngtech.archunit.core.domain.JavaClasses;
//import com.tngtech.archunit.core.importer.ImportOption;
//import com.tngtech.archunit.junit.AnalyzeClasses;
//import com.tngtech.archunit.junit.ArchTest;
//import com.tngtech.archunit.lang.ArchRule;
//import jakarta.persistence.Enumerated;
//import java.util.List;
//import org.springframework.stereotype.Service;
//
//@AnalyzeClasses(packages = "com.astronity.pos", importOptions = ImportOption.DoNotIncludeTests.class)
//class ArchitectureTest {
//
//    private static final String BASE = "com.astronity.pos";
//
//    private static final List<String> FEATURES = List.of(
//            "auth", "store", "menu", "table", "order",
//            "payment", "kitchen", "customer", "inventory", "report");
//
//    // A feature may use another feature's service interface, dto and enums,
//    // never its impl, repository or entity.
//    @ArchTest
//    static void features_only_use_each_others_public_parts(JavaClasses classes) {
//        for (String feature : FEATURES) {
//            String pkg = BASE + "." + feature;
//            noClasses().that().resideOutsideOfPackage(pkg + "..")
//                    .should().dependOnClassesThat().resideInAnyPackage(
//                            pkg + ".service.impl..",
//                            pkg + ".repository..",
//                            pkg + ".entity..")
//                    .as("Only " + feature + "/ may use its own impl, repository and entity")
//                    .check(classes);
//        }
//    }
//
//    // Controller → Service → Repository: controllers never skip the service.
//    @ArchTest
//    static final ArchRule controllers_dont_use_repositories_or_entities =
//            noClasses().that().resideInAPackage("..controller..")
//                    .should().dependOnClassesThat().resideInAnyPackage("..repository..", "..entity..");
//
//    // Callers inject OrderService, never OrderServiceImpl.
//    @ArchTest
//    static final ArchRule nobody_depends_on_impl =
//            noClasses().that().resideOutsideOfPackage("..service.impl..")
//                    .should().dependOnClassesThat().resideInAPackage("..service.impl..");
//
//    // impl/ holds the only classes annotated @Service.
//    @ArchTest
//    static final ArchRule services_live_in_impl =
//            classes().that().areAnnotatedWith(Service.class)
//                    .and().resideOutsideOfPackage(BASE + ".common..")
//                    .should().resideInAPackage("..service.impl..");
//
//    // Enums are mapped by their JpaConverter, never by @Enumerated.
//    @ArchTest
//    static final ArchRule no_enumerated_fields =
//            noFields().should().beAnnotatedWith(Enumerated.class);
//}
