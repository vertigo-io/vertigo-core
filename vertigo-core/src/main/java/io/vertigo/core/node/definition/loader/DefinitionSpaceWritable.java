/**
 * vertigo - application development platform
 *
 * Copyright (C) 2013-2023, Vertigo.io, team@vertigo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.vertigo.core.node.definition.loader;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.json.JsonExclude;
import io.vertigo.core.node.definition.Definition;
import io.vertigo.core.node.definition.DefinitionSpace;

/**
 * Default {@link DefinitionSpace}: {@link DefinitionSpaceLoader} registers the definitions during the boot, then the registration closes.
 * - the registration is not thread-safe, because the boot runs on one thread
 *
 * @author pchretien
 */
public final class DefinitionSpaceWritable implements DefinitionSpace {
	@JsonExclude
	private final Map<String, Definition> definitions = new LinkedHashMap<>();
	private final AtomicBoolean locked = new AtomicBoolean(false);

	public DefinitionSpaceWritable() {
		super();
	}

	/**
	 * Fails after the end of the registration.
	 * Fails when the name is already registered.
	 */
	public void registerDefinition(final Definition definition) {
		Assertion.check()
				.isFalse(locked.get(), "Registration is now closed. A definition can be registered only during the boot phase")
				.isNotNull(definition, "A definition can't be null.")
				.isFalse(definitions.containsKey(definition.getName()), "this definition '{0}' is already registered", definition.getName());
		//---
		definitions.put(definition.getName(), definition);
	}

	@Override
	public boolean contains(final String name) {
		Assertion.check().isNotBlank(name);
		//---
		return definitions.containsKey(name);
	}

	@Override
	public <D extends Definition> D resolve(final String name, final Class<D> clazz) {
		Assertion.check()
				.isNotNull(name)
				.isNotNull(clazz);
		//-----
		final Definition definition = definitions.get(name);
		Assertion.check()
				.isNotNull(definition, "Definition '{0}' of type '{1}' not found in ({2})", name, clazz.getSimpleName(), definitions.keySet());
		return clazz.cast(definition);
	}

	@Override
	public Set<Class<? extends Definition>> getAllTypes() {
		return definitions.values()
				.stream()
				.map(Definition::getClass)
				.collect(Collectors.toSet());
	}

	@Override
	public <C extends Definition> Set<C> getAll(final Class<C> clazz) {
		Assertion.check().isNotNull(clazz); // The type of the searched objects cannot be null
		//-----
		return definitions.values()
				.stream()
				.filter(definition -> clazz.isAssignableFrom(definition.getClass()))
				.map(clazz::cast)
				.sorted(Comparator.comparing(Definition::getName))
				.collect(Collectors.toSet());
	}

	public void clear() {
		definitions.clear();
	}

	/**
	 * After this call, a registration of a definition fails.
	 */
	void closeRegistration() {
		// The registration is now closed.
		locked.set(true);
	}
}
