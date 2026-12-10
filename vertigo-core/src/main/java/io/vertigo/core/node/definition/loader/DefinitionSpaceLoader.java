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

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.component.ComponentSpace;
import io.vertigo.core.node.component.CoreComponent;
import io.vertigo.core.node.component.loader.ComponentSpaceLoader;
import io.vertigo.core.node.config.DefinitionProviderConfig;
import io.vertigo.core.node.config.ModuleConfig;
import io.vertigo.core.node.definition.Definition;
import io.vertigo.core.node.definition.DefinitionProvider;
import io.vertigo.core.node.definition.DefinitionSupplier;

/**
 * Loads the definitions into the definition space, during the boot.
 * - first the definition providers that the modules declare, module by module
 * - then the components that implement {@link DefinitionProvider}
 *
 * @author pchretien
 */
public final class DefinitionSpaceLoader {
	private final DefinitionSpaceWritable definitionSpaceWritable;
	private final ComponentSpace componentSpace;

	public static DefinitionSpaceLoader startLoading(final DefinitionSpaceWritable definitionSpaceWritable, final ComponentSpace componentSpace) {
		return new DefinitionSpaceLoader(definitionSpaceWritable, componentSpace);
	}

	private DefinitionSpaceLoader(final DefinitionSpaceWritable definitionSpaceWritable, final ComponentSpace componentSpace) {
		Assertion.check()
				.isNotNull(definitionSpaceWritable)
				.isNotNull(componentSpace);
		//-----
		this.definitionSpaceWritable = definitionSpaceWritable;
		this.componentSpace = componentSpace;
	}

	/**
	 * Creates the definition providers of each module, then registers the definitions that they give.
	 * A definition provider can inject the components and receive params.
	 */
	public DefinitionSpaceLoader loadDefinitions(final List<ModuleConfig> moduleConfigs) {
		Assertion.check()
				.isNotNull(moduleConfigs);
		//--
		final Stream<Definition> definitions = moduleConfigs
				.stream()
				.flatMap(moduleConfig -> provide(moduleConfig.definitionProviderConfigs()))
				.map(supplier -> supplier.get(definitionSpaceWritable));

		definitions.forEach(definitionSpaceWritable::registerDefinition);
		return this;
	}

	/**
	 * Registers the definitions of each component that implements {@link DefinitionProvider}, in the order of registration of the components.
	 */
	public DefinitionSpaceLoader loadDefinitionsFromComponents() {
		//--
		final Stream<Definition> definition = componentSpace.keySet()
				.stream()
				.map(key -> componentSpace.resolve(key, CoreComponent.class))
				.filter(component -> DefinitionProvider.class.isAssignableFrom(component.getClass()))
				.flatMap(component -> ((DefinitionProvider) component).get(definitionSpaceWritable).stream())
				.map(definitionSupplier -> definitionSupplier.get(definitionSpaceWritable));

		definition.forEach(definitionSpaceWritable::registerDefinition);
		return this;
	}

	private Stream<DefinitionSupplier> provide(final List<DefinitionProviderConfig> definitionProviderConfigs) {
		return definitionProviderConfigs
				.stream()
				.map(this::createDefinitionProvider)
				.flatMap(definitionProvider -> definitionProvider.get(definitionSpaceWritable).stream());
	}

	private DefinitionProvider createDefinitionProvider(final DefinitionProviderConfig definitionProviderConfig) {
		final DefinitionProvider definitionProvider = ComponentSpaceLoader.createInstance(definitionProviderConfig.definitionProviderClass(), componentSpace, Optional.empty(),
				definitionProviderConfig.params());

		definitionProviderConfig.definitionResourceConfigs()
				.forEach(definitionProvider::addDefinitionResourceConfig);

		return definitionProvider;
	}

	/**
	 * Closes the registration: a later registration of a definition fails.
	 */
	public void endLoading() {
		definitionSpaceWritable.closeRegistration();
	}
}
