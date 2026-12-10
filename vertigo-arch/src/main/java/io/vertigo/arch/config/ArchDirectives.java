package io.vertigo.arch.config;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Enables the optional rules of {@link io.vertigo.arch.ArchChecker}.
 * - no-cycle: the declared dependencies between modules make no cycle
 * - no-direct-impl-dep: in the scope, a class outside an impl package does not depend on a class inside an impl package
 * - a directive that the YAML does not give is disabled
 *
 * In YAML:
 *
 *     directives:
 *       no-cycle: true
 *       no-direct-impl-dep: true
 *
 * @author pchretien
 */
public record ArchDirectives(
		@JsonProperty("no-cycle") boolean noCycle,
		@JsonProperty("no-direct-impl-dep") boolean noDirectImplDep) {

	static ArchDirectives none() {
		return new ArchDirectives(false, false);
	}
}
