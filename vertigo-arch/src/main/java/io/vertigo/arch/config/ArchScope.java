package io.vertigo.arch.config;

import java.util.List;

/**
 * The packages that the rules check.
 * - each class of the scope belongs to a module, except the classes of an excluded package
 * - each module can depend on an excluded package, for example java.** or jakarta.**
 *
 * @param path the root package path, for example "io.vertigo.acme.**"
 * @param excludes the excluded package paths, or null for none
 * @author pchretien
 */
public record ArchScope(
		String path,
		String description,
		List<String> excludes) {

	public ArchScope {
		if (path == null || path.isBlank()) {
			throw new IllegalArgumentException("scope.path is required");
		}
	}

	public List<String> excludes() {
		return excludes != null ? excludes : List.of();
	}

}
