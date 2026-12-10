package io.vertigo.arch;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.StreamSupport;

import com.tngtech.archunit.core.domain.JavaClasses;

import io.vertigo.arch.config.ArchConfig;
import io.vertigo.arch.config.ArchModule;
import io.vertigo.arch.config.ArchYamlConfigLoader;

/**
 * Checks the compiled classes against the dependency rules between the modules of a scope.
 * - the paths of two modules never overlap
 * - each class of the scope belongs to a module, except the classes of an excluded package
 * - a module depends only on itself, on its declared dependencies and on the excluded packages
 * - each declared dependency is used
 * - each enabled directive adds one more rule, see {@link io.vertigo.arch.config.ArchDirectives}
 *
 * Usage from a JUnit 5 ArchTest method:
 *
 *     ArchChecker.check(classes, new File("src/test/java/com/acme/acme-modules.yaml"));
 *
 * @author pchretien
 */
public final class ArchChecker {

	private ArchChecker() {
	}

	/**
	 * Checks the classes against the rules of each YAML file.
	 * A rule that fails throws an AssertionError.
	 * A missing file, or an unknown dependency name, throws an IllegalArgumentException.
	 */
	public static void check(final JavaClasses classes, final File... files) {
		Objects.requireNonNull(classes, "classes are required");
		Objects.requireNonNull(files, "files are required");
		for (final File file : files) {
			checkOne(ArchYamlConfigLoader.parseYaml(file), classes);
		}
	}

	/** Same rules as {@link #check(JavaClasses, File...)}, from a config built in Java. */
	public static void check(final JavaClasses classes, final ArchConfig config) {
		Objects.requireNonNull(classes, "classes are required");
		Objects.requireNonNull(config, "config is required");
		checkOne(config, classes);
	}

	// ─── Per-config checks ────────────────────────────────────────────────────

	private static void checkOne(final ArchConfig config, final JavaClasses classes) {
		checkNoIntersection(config);
		checkCoverage(config, classes);
		checkIsolation(config, classes);
		checkNoOrphanDeps(config, classes);
		if (config.directives().noCycle()) {
			checkNoCycle(config);
		}
		if (config.directives().noDirectImplDep()) {
			checkNoDirectImplDep(config, classes);
		}
	}

	// The paths of two modules never overlap: a class belongs to one module at most.
	private static void checkNoIntersection(final ArchConfig config) {
		record ModuleEntry(String name, String prefix, boolean recursive) {}

		final List<ModuleEntry> entries = config.modules().entrySet().stream()
				.map(e -> {
					final String path = e.getValue().path();
					final boolean recursive = path.endsWith(".**");
					final String prefix = recursive ? path.substring(0, path.length() - 3) : path;
					return new ModuleEntry(e.getKey(), prefix, recursive);
				})
				.toList();

		for (int i = 0; i < entries.size(); i++) {
			for (int j = i + 1; j < entries.size(); j++) {
				final ModuleEntry a = entries.get(i);
				final ModuleEntry b = entries.get(j);
				if (pathsOverlap(a.prefix(), a.recursive(), b.prefix(), b.recursive())) {
					throw new AssertionError("Modules '" + a.name()
							+ "' and '" + b.name() + "' have overlapping package paths");
				}
			}
		}
	}

	// Two paths overlap when one class can match both. An exact path (without .**) does not match the subpackages.
	private static boolean pathsOverlap(final String p1, final boolean r1, final String p2, final boolean r2) {
		if (r1 && r2) {
			return p1.equals(p2) || p1.startsWith(p2 + ".") || p2.startsWith(p1 + ".");
		}
		if (!r1 && !r2) {
			return p1.equals(p2);
		}
		// one path is exact and the other is recursive: the exact package must be inside the recursive path
		final String exact = r1 ? p2 : p1;
		final String recPrefix = r1 ? p1 : p2;
		return exact.equals(recPrefix) || exact.startsWith(recPrefix + ".");
	}

	// Each class of the scope, except the classes of an excluded package, belongs to a declared module.
	private static void checkCoverage(final ArchConfig config, final JavaClasses classes) {
		final String scopePattern = archPattern(config.scope().path());
		final String[] excludePatterns = config.scope().excludes().stream()
				.map(ArchChecker::archPattern)
				.toArray(String[]::new);
		final String[] modulePatterns = config.modules().values().stream()
				.map(def -> archPattern(def.path()))
				.toArray(String[]::new);

		classes()
				.that().resideInAPackage(scopePattern)
				.and().resideOutsideOfPackages(excludePatterns)
				.should().resideInAnyPackage(modulePatterns)
				.as("Every class in [" + config.scope().path() + "] must belong to a declared module")
				.check(classes);
	}

	// A module depends only on itself, on its declared dependencies and on the excluded packages.
	private static void checkIsolation(final ArchConfig config, final JavaClasses classes) {
		final Map<String, String> allPatterns = buildPatternIndex(config);
		final String[] basePatterns = config.scope().excludes().stream()
				.map(ArchChecker::archPattern)
				.toArray(String[]::new);

		config.modules().forEach((name, def) -> {
			for (final String dep : def.deps()) {
				if (!allPatterns.containsKey(dep)) {
					throw new IllegalArgumentException("Unknown dep '" + dep + "' in module '"
							+ name + "' — known: " + allPatterns.keySet());
				}
			}

			final List<String> allowed = new ArrayList<>();
			allowed.add(archPattern(def.path()));
			allowed.addAll(Arrays.asList(basePatterns));
			for (final String dep : def.deps()) {
				allowed.add(allPatterns.get(dep));
			}

			final String depLabel = def.deps().isEmpty() ? "self"
					: "self, " + String.join(", ", def.deps());

			classes()
					.that().resideInAnyPackage(archPattern(def.path()))
					.should().onlyDependOnClassesThat()
					.resideInAnyPackage(allowed.toArray(String[]::new))
					.as("Module '" + name + "' may only depend on [" + depLabel + "]")
					.check(classes);
		});
	}

	// Each declared dependency of a module is used by at least one class of the module.
	private static void checkNoOrphanDeps(final ArchConfig config, final JavaClasses classes) {
		final Map<String, String> allPatterns = buildPatternIndex(config);

		config.modules().forEach((name, def) -> {
			final String modulePrefix = packagePrefix(archPattern(def.path()));

			for (final String dep : def.deps()) {
				final String depPrefix = packagePrefix(allPatterns.get(dep));

				final boolean used = StreamSupport.stream(classes.spliterator(), false)
						.filter(c -> matchesPrefix(c.getPackageName(), modulePrefix))
						.anyMatch(c -> c.getDirectDependenciesFromSelf().stream()
								.anyMatch(d -> matchesPrefix(d.getTargetClass().getPackageName(), depPrefix)));

				if (!used) {
					throw new AssertionError("Module '" + name + "' declares dep '" + dep
							+ "' but never uses it (orphan dependency)");
				}
			}
		});
	}

	// ─── Directive checks ────────────────────────────────────────────────────

	// The declared dependencies between modules make no cycle. A dependency on a lib is ignored.
	private static void checkNoCycle(final ArchConfig config) {
		final Set<String> moduleNames = config.modules().keySet();
		final Set<String> visited = new HashSet<>();
		final Deque<String> path = new ArrayDeque<>();

		for (final String start : moduleNames) {
			if (!visited.contains(start)) {
				visitForCycle(start, config.modules(), moduleNames, visited, path);
			}
		}
	}

	private static void visitForCycle(
			final String current,
			final Map<String, ArchModule> modules,
			final Set<String> moduleNames,
			final Set<String> visited,
			final Deque<String> path) {
		path.addLast(current);

		final ArchModule def = modules.get(current);
		if (def != null) {
			for (final String dep : def.deps()) {
				if (!moduleNames.contains(dep)) {
					continue; // a dependency on a lib: ignore it
				}
				if (path.contains(dep)) {
					final List<String> cycle = new ArrayList<>(path);
					cycle.add(dep);
					throw new AssertionError("Cycle detected in module dependencies: "
							+ String.join(" → ", cycle));
				}
				if (!visited.contains(dep)) {
					visitForCycle(dep, modules, moduleNames, visited, path);
				}
			}
		}

		path.removeLast();
		visited.add(current);
	}

	// In the scope, a class outside an impl package does not depend on a class inside an impl package.
	private static void checkNoDirectImplDep(final ArchConfig config, final JavaClasses classes) {
		final String scopePattern = archPattern(config.scope().path());
		final String[] excludePatterns = config.scope().excludes().stream()
				.map(ArchChecker::archPattern)
				.toArray(String[]::new);

		noClasses()
				.that().resideInAPackage(scopePattern)
				.and().resideOutsideOfPackages(excludePatterns)
				.and().resideOutsideOfPackage("..impl..")
				.should().dependOnClassesThat().resideInAPackage("..impl..")
				.as("No class outside impl may depend on impl classes within [" + config.scope().path() + "]")
				.check(classes);
	}

	// ─── Helpers ─────────────────────────────────────────────────────────────

	// The ArchUnit pattern of each module and of each lib, by name.
	private static Map<String, String> buildPatternIndex(final ArchConfig config) {
		final Map<String, String> index = new LinkedHashMap<>();
		config.modules().forEach((name, def) -> index.put(name, archPattern(def.path())));
		if (config.libs() != null) {
			config.libs().forEach((name, path) -> index.put(name, archPattern(path)));
		}
		return index;
	}

	// Removes the recursive suffix of an ArchUnit pattern: "io.vertigo.core.lang.." gives "io.vertigo.core.lang".
	private static String packagePrefix(final String archUnitPattern) {
		if (archUnitPattern.endsWith("..")) {
			return archUnitPattern.substring(0, archUnitPattern.length() - 2);
		}
		return archUnitPattern;
	}

	// The package is the prefix or one of its subpackages: io.vertigo.corex does not match io.vertigo.core.
	private static boolean matchesPrefix(final String packageName, final String prefix) {
		return packageName.equals(prefix) || packageName.startsWith(prefix + ".");
	}

	/** Converts a path to an ArchUnit pattern: "io.vertigo.core.lang.**" gives "io.vertigo.core.lang..". */
	static String archPattern(final String path) {
		if (path.endsWith(".**")) {
			return path.substring(0, path.length() - 3) + "..";
		}
		return path;
	}
}
