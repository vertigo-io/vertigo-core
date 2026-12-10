package io.vertigo.arch.config;

import java.util.List;

/**
 * A module: a package path and the names of its allowed dependencies.
 *
 * @param path the package path, for example "io.vertigo.acme.api.**". Without .** at the end, the path does not match the subpackages.
 * @param deps the names of other modules or of libs, see {@link ArchConfig#libs()}, or null for none
 * @author pchretien
 */
public record ArchModule(
		String path,
		String description,
		List<String> deps) {

	public ArchModule {
		if (path == null || path.isBlank()) {
			throw new IllegalArgumentException("module.path is required");
		}
	}

	public List<String> deps() {
		return deps != null ? deps : List.of();
	}
}
