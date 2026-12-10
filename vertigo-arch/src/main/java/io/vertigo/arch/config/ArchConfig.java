package io.vertigo.arch.config;

import java.util.Map;
import java.util.Objects;

/**
 * The scope, the modules, the libs and the directives that {@link io.vertigo.arch.ArchChecker} checks.
 * - {@link ArchYamlConfigLoader} reads it from a YAML file
 * - {@link ArchConfigBuilder} builds it in Java
 *
 * @param libs the package path of each lib, by lib name, or null
 * @param modules each module by name, at least one
 * @param directives the enabled directives, or null for none
 * @author pchretien
 */
public record ArchConfig(
		ArchScope scope,
		Map<String, String> libs,
		Map<String, ArchModule> modules,
		ArchDirectives directives) {

	public ArchConfig {
		Objects.requireNonNull(scope, "scope is required");
		Objects.requireNonNull(modules, "modules are required");
		//---
		if (modules.isEmpty()) {
			throw new IllegalArgumentException("at least one module must be declared");
		}
		if (directives == null) {
			directives = ArchDirectives.none();
		}
	}

	/** Starts a builder for the scope with this package path, for example "io.vertigo.acme.**". */
	public static ArchConfigBuilder builder(final String path) {
		return new ArchConfigBuilder(path);
	}
}
