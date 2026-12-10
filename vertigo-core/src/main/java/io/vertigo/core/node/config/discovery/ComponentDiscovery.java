/**
 * vertigo - application development platform
 *
 * Copyright (C) 2013-2025, Vertigo.io, team@vertigo.io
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
package io.vertigo.core.node.config.discovery;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.ClassSelector;
import io.vertigo.core.lang.ClassSelector.ClassConditions;
import io.vertigo.core.node.component.Amplifier;
import io.vertigo.core.node.component.CoreComponent;
import io.vertigo.core.node.component.Plugin;
import io.vertigo.core.node.config.ModuleConfigBuilder;

/**
 * Finds the components of a package tree and adds them to a module.
 *
 * @author mlaroche
 */
final class ComponentDiscovery {

	private ComponentDiscovery() {
		//private
	}

	/**
	 * Adds to the module each component of the package tree.
	 * - discovery skips the abstract classes and the classes marked {@link NotDiscoverable}
	 * - each api needs exactly one impl in the package tree
	 * - an impl without api becomes a component without api
	 * - an amplifier api needs at least one declared method, else discovery skips it
	 * - discovery does not check the plugin apis: addPlugin finds the api of each plugin impl
	 */
	static void registerComponents(final String packagePrefix, final ModuleConfigBuilder moduleConfigBuilder) {
		Assertion.check()
				.isNotBlank(packagePrefix)
				.isNotNull(moduleConfigBuilder);
		//---
		final Collection<Class> components = ClassSelector
				.from(packagePrefix)
				.filterClasses(ClassConditions.subTypeOf(CoreComponent.class))
				.filterClasses(ClassConditions.isAbstract().negate())// skip the abstract classes
				// skip the classes marked NotDiscoverable
				.filterClasses(ClassConditions.annotatedWith(NotDiscoverable.class).negate())
				.findClasses();
		registerComponents(components, moduleConfigBuilder);
	}

	private static void registerComponents(final Collection<Class> components, final ModuleConfigBuilder moduleConfigBuilder) {
		Assertion.check()
				.isNotNull(components)
				.isNotNull(moduleConfigBuilder);
		// ---
		//API
		final Collection<Class> allApiClasses = ClassSelector
				.from(components)
				.filterClasses(ClassConditions.interfaces())
				// discovery does not check the plugin apis
				.filterClasses(ClassConditions.subTypeOf(Plugin.class).negate())
				.findClasses();

		final Collection<Class> proxyClasses = ClassSelector
				.from(allApiClasses)
				.filterClasses(ClassConditions.subTypeOf(Amplifier.class))
				.filterClasses(clazz -> clazz.getDeclaredMethods().length != 0)// an amplifier needs at least one method
				.findClasses();

		final Collection<Class> apiClasses = ClassSelector
				.from(allApiClasses)
				.filterClasses(ClassConditions.subTypeOf(Amplifier.class).negate())
				.findClasses();

		//Impl
		final Collection<Class> implClasses = ClassSelector
				.from(components)
				.filterClasses(ClassConditions.interfaces().negate())
				.findClasses();

		//ComponentsImpl
		final Collection<Class> componentsImplClasses = ClassSelector
				.from(implClasses)
				//Plugins are handled separately
				.filterClasses(ClassConditions.subTypeOf(Plugin.class).negate())
				.findClasses();

		//PluginsImpl
		final Collection<Class> pluginsImplClasses = ClassSelector
				.from(implClasses)
				.filterClasses(ClassConditions.subTypeOf(Plugin.class))
				.findClasses();

		final Map<Class, Class> apiImplMap = new HashMap<>();
		final Collection<Class> myImplClasses = new ArrayList<>(componentsImplClasses);
		//---
		for (final Class apiClazz : apiClasses) {
			final Collection<Class> candidates = ClassSelector
					.from(componentsImplClasses)
					.filterClasses(ClassConditions.subTypeOf(apiClazz))
					.findClasses();
			// ---
			Assertion.check()
					.isFalse(candidates.isEmpty(), "No implentation found for the api {0}", apiClazz)
					.isTrue(candidates.size() == 1, "Multiple implentations found for the api {0}", apiClazz);
			// ---
			final Class implClass = candidates.stream().findFirst().orElseThrow();
			myImplClasses.remove(implClass);
			apiImplMap.put(apiClazz, implClass);
		}
		//---
		// Amplifiers
		proxyClasses
				.forEach(moduleConfigBuilder::addAmplifier);

		// With API
		apiImplMap
				.forEach((key, value) -> moduleConfigBuilder.addComponent(key, value));

		// Without API
		myImplClasses
				.forEach(moduleConfigBuilder::addComponent);

		//Plugins
		pluginsImplClasses
				.forEach(moduleConfigBuilder::addPlugin);
	}
}
