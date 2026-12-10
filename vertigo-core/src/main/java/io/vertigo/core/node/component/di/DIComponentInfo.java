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
package io.vertigo.core.node.component.di;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Set;

import jakarta.inject.Inject;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.ListBuilder;
import io.vertigo.core.util.ClassUtil;

/**
 * A component as the reactor sees it: its id, its impl class and its dependencies.
 * - a dependency that a local param gives is not in the list
 *
 * @author prahmoune, pchretien
 */
record DIComponentInfo(
		String id,
		Class<?> implClass,
		Collection<DIDependency> dependencies) {

	DIComponentInfo(final String id, final Class<?> implClass, final Set<String> params) {
		this(id, implClass, buildDependencies(implClass, params));
		Assertion.check()
				.isNotBlank(id)
				.isNotNull(implClass)
				.isNotNull(params);
	}

	@Override
	public String toString() {
		// Used in the error messages of the reactor
		return id + "<" + implClass.getSimpleName() + ">";
	}

	private static Collection<DIDependency> buildDependencies(final Class<?> implClass, final Set<String> params) {
		final ListBuilder<DIDependency> dependenciesBuilder = new ListBuilder<>();
		// The local params are known, so the dependency analysis ignores them.
		populateConstructorDependencies(dependenciesBuilder, implClass, params);
		populateFieldDependencies(dependenciesBuilder, implClass, params);
		return dependenciesBuilder.unmodifiable().build();
	}

	private static void populateConstructorDependencies(final ListBuilder<DIDependency> dependenciesBuilder, final Class<?> implClass, final Set<String> params) {
		final Constructor<?> constructor = DIAnnotationUtil.findInjectableConstructor(implClass);
		// Build the list of its dependencies.
		for (int i = 0; i < constructor.getParameterTypes().length; i++) {
			final DIDependency dependency = new DIDependency(constructor, i);
			if (!params.contains(dependency.getName())) {
				dependenciesBuilder.add(dependency);
			}
		}
	}

	private static void populateFieldDependencies(final ListBuilder<DIDependency> dependenciesBuilder, final Class<?> implClass, final Set<String> params) {
		final Collection<Field> fields = ClassUtil.getAllFields(implClass, Inject.class);
		for (final Field field : fields) {
			// Build the dependency of the field.
			final DIDependency dependency = new DIDependency(field);
			if (!params.contains(dependency.getName())) {
				dependenciesBuilder.add(dependency);
			}
		}
	}
}
