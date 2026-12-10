package io.vertigo.arch.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.tngtech.archunit.core.domain.JavaClasses;

import io.vertigo.arch.ArchChecker;

/**
 * Builds an {@link ArchConfig} in Java.
 * - {@link ArchConfig#builder(String)} starts the builder
 * - path, deps and description apply to the current module: the last one that {@link #module(String)} declared
 *
 * For example:
 *
 *     ArchConfig.builder("io.vertigo.acme.**")
 *         .exclude("java.**", "io.vertigo.core.**")
 *         .lib("gson", "com.google.gson.**")
 *         .module("api").path("io.vertigo.acme.api.**")
 *         .module("impl").path("io.vertigo.acme.impl.**").deps("api", "gson")
 *         .check(classes);
 *
 * @author pchretien
 */
public final class ArchConfigBuilder {
	private final String scopePath;
	private String scopeDescription;
	private final List<String> excludes = new ArrayList<>();
	private final Map<String, String> libs = new LinkedHashMap<>();
	private final Map<String, ArchModule> modules = new LinkedHashMap<>();

	// directives
	private boolean noCycle;
	private boolean noDirectImplDep;

	// the current module: it goes into modules at the next call to module() or build()
	private String pendingModuleName;
	private String pendingModulePath;
	private String pendingModuleDescription;
	private List<String> pendingModuleDeps;

	ArchConfigBuilder(final String scopePath) {
		Objects.requireNonNull(scopePath, "scope path is required");
		//---
		this.scopePath = scopePath;
	}

	/** Sets the description of the current module, or of the scope before the first call to {@link #module(String)}. */
	public ArchConfigBuilder description(final String description) {
		if (pendingModuleName != null) {
			pendingModuleDescription = description;
		} else {
			//no module yet: the description is for the scope
			scopeDescription = description;
		}
		return this;
	}

	/** Removes these package paths from the scope. Each module can depend on them. */
	public ArchConfigBuilder exclude(final String... patterns) {
		excludes.addAll(Arrays.asList(patterns));
		return this;
	}

	/** Declares an external lib, with its package path. A module that depends on it gives its name to {@link #deps(String...)}. */
	public ArchConfigBuilder lib(final String name, final String pattern) {
		Objects.requireNonNull(name, "lib name is required");
		Objects.requireNonNull(pattern, "lib pattern is required");
		//---
		libs.put(name, pattern);
		return this;
	}

	/** Declares a module and makes it the current module. */
	public ArchConfigBuilder module(final String name) {
		Objects.requireNonNull(name, "module name is required");
		//---
		flushPendingModule();
		//---
		pendingModuleName = name;
		pendingModulePath = null;
		pendingModuleDescription = null;
		pendingModuleDeps = null;
		return this;
	}

	/**
	 * Sets the package path of the current module.
	 * Without this call, the scope "io.vertigo.acme.**" and the module "api" give the path "io.vertigo.acme.api.**".
	 * A call before {@link #module(String)} throws an IllegalStateException.
	 */
	public ArchConfigBuilder path(final String path) {
		Objects.requireNonNull(path, "module path is required");
		if (pendingModuleName == null) {
			throw new IllegalStateException("call module() before path()");
		}
		pendingModulePath = path;
		return this;
	}

	/**
	 * Sets the dependencies of the current module, by the names of other modules or of libs.
	 * A call before {@link #module(String)} throws an IllegalStateException.
	 */
	public ArchConfigBuilder deps(final String... deps) {
		if (pendingModuleName == null) {
			throw new IllegalStateException("call module() before deps()");
		}
		pendingModuleDeps = Arrays.asList(deps);
		return this;
	}

	/** Enables a directive: "no-cycle" or "no-direct-impl-dep". Another name throws an IllegalArgumentException. */
	public ArchConfigBuilder directive(final String name) {
		Objects.requireNonNull(name, "directive name is required");
		//---
		switch (name) {
			case "no-cycle" -> noCycle = true;
			case "no-direct-impl-dep" -> noDirectImplDep = true;
			default -> throw new IllegalArgumentException("Unknown directive: '" + name
					+ "' — supported: no-cycle, no-direct-impl-dep");
		}
		return this;
	}

	public ArchConfig build() {
		flushPendingModule();
		final var scope = new ArchScope(scopePath, scopeDescription,
				excludes.isEmpty() ? null : List.copyOf(excludes));
		return new ArchConfig(scope,
				libs.isEmpty() ? null : Map.copyOf(libs),
				Map.copyOf(modules),
				new ArchDirectives(noCycle, noDirectImplDep));
	}

	/** Builds the config, then checks the classes against it. A rule that fails throws an AssertionError. */
	public void check(final JavaClasses classes) {
		ArchChecker.check(classes, build());
	}

	// ─── private helpers ────────────────────────────────────────────────────

	private void flushPendingModule() {
		if (pendingModuleName == null) {
			return;
		}
		final String resolvedPath = pendingModulePath != null
				? pendingModulePath
				: defaultPath(pendingModuleName);
		modules.put(pendingModuleName, new ArchModule(resolvedPath, pendingModuleDescription, pendingModuleDeps));
	}

	private String defaultPath(final String moduleName) {
		if (scopePath.endsWith(".**")) {
			return scopePath.substring(0, scopePath.length() - 2) + moduleName + ".**";
		}
		return scopePath + "." + moduleName + ".**";
	}
}
