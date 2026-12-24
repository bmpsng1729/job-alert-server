package com.jobalert.server;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;

/** Dependencies point inwards: adapter, then service, then domain. */
@AnalyzeClasses(packages = "com.jobalert.server", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTests {

	private static final String DOMAIN = "com.jobalert.server.domain..";
	private static final String SERVICE = "com.jobalert.server.service..";

	@ArchTest
	static final ArchRule domainIsPlainJava = classes().that().resideInAPackage(DOMAIN)
			.should().onlyDependOnClassesThat().resideInAnyPackage("java..", DOMAIN);

	@ArchTest
	static final ArchRule serviceKnowsNoAdaptersOrFrameworks = classes().that().resideInAPackage(SERVICE)
			.should().onlyDependOnClassesThat().resideInAnyPackage("java..", DOMAIN, SERVICE,
					"org.springframework.stereotype..", "org.springframework.transaction.annotation..");

	@ArchTest
	static final ArchRule outgoingAdaptersAreUsedOnlyThroughPorts = noClasses()
			.that().resideOutsideOfPackage("com.jobalert.server.adapter.out..")
			.should().dependOnClassesThat().resideInAPackage("com.jobalert.server.adapter.out..");

	@ArchTest
	static final ArchRule jpaEntitiesStayInRepository = classes().that().areAnnotatedWith(Entity.class)
			.should().resideInAPackage("com.jobalert.server.adapter.out.repository.entity..")
			.andShould().onlyHaveDependentClassesThat().resideInAPackage("com.jobalert.server.adapter.out.repository..");
}
