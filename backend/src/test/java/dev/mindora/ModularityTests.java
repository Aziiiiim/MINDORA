package dev.mindora;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * Enforces the modular monolith rules (see ADR 0001): no cycles between modules and no access to
 * another module's internals.
 */
class ModularityTests {

	private final ApplicationModules modules = ApplicationModules.of(MindoraApplication.class);

	@Test
	void verifiesModuleBoundaries() {
		modules.verify();
	}

	@Test
	void writesModuleDocumentation() {
		new Documenter(modules).writeDocumentation();
	}

}
