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
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import jakarta.inject.Inject;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.component.Container;
import io.vertigo.core.util.ClassUtil;

/**
 * Creates instances and injects their dependencies from a {@link Container}.
 * - a dependency of type Optional is empty when the container does not have its id
 * - a dependency of type List gets the component with the target id, and each component whose id starts with the target id and '#'
 * - {@link io.vertigo.core.param.ParamValue} gives the id, otherwise the id comes from the simple name of the type
 * - the injector does not call start or stop
 *
 * @author pchretien
 */
public final class DIInjector {

	private DIInjector() {
		// The constructor is private: the class has only static methods.
	}

	/**
	 * Calls the injectable constructor, then injects the fields that carry {@link Inject}.
	 * Any error becomes an exception that gives the name of the class.
	 */
	public static <T> T newInstance(final Class<T> clazz, final Container container) {
		Assertion.check()
				.isNotNull(clazz)
				.isNotNull(container);
		//-----
		// The catch block adds the name of the class to any error.
		try {
			final T instance = createInstance(clazz, container);
			injectMembers(instance, container);
			return instance;
		} catch (final Exception e) {
			throw new DIException("Error when creating new component : '" + clazz.getName() + "'", e);
		}
	}

	private static <T> T createInstance(final Class<T> clazz, final Container container) {
		//There is exactly one public injectable constructor.
		final Constructor<T> constructor = DIAnnotationUtil.findInjectableConstructor(clazz);
		// Find the arguments
		final Object[] constructorParameters = findConstructorParameters(container, constructor);
		return ClassUtil.newInstance(constructor, constructorParameters);
	}

	/**
	 * Injects the fields that carry {@link Inject}, in the class and in its superclasses.
	 * A field that is not primitive must be null before the injection.
	 */
	public static void injectMembers(final Object instance, final Container container) {
		Assertion.check()
				.isNotNull(instance)
				.isNotNull(container);
		//---
		final Collection<Field> fields = ClassUtil.getAllFields(instance.getClass(), Inject.class);
		for (final Field field : fields) {
			final DIDependency dependency = new DIDependency(field);
			final Object injected = getInjected(container, dependency);

			// A field that is not primitive must still be null
			Assertion.check()
					.when(!field.getType().isPrimitive(), () -> Assertion.check()
							.isTrue(null == ClassUtil.get(instance, field), "field '{0}' is already initialized", field));
			ClassUtil.set(instance, field, injected);
		}
	}

	private static Object[] findConstructorParameters(final Container container, final Constructor<?> constructor) {
		final Object[] parameters = new Object[constructor.getParameterTypes().length];
		for (int i = 0; i < constructor.getParameterTypes().length; i++) {
			final DIDependency dependency = new DIDependency(constructor, i);
			parameters[i] = getInjected(container, dependency);
		}
		return parameters;
	}

	private static Object getInjected(final Container container, final DIDependency dependency) {
		if (dependency.isOptional()) {
			if (container.contains(dependency.getName())) {
				// Put the value in an Optional. The value can be null.
				// Example: <param name="opt-port" value="a value that can be null or not">
				return Optional.ofNullable(container.resolve(dependency.getName(), dependency.getType()));
			}
			//
			return Optional.empty();
		} else if (dependency.isList()) {
			// Find all the components of the required type
			final List<Object> list = new ArrayList<>();

			// Sort the ids to follow the declaration: 'id', then 'id#1', 'id#2'...
			// Trap: the string sort puts 'id#10' before 'id#2'.
			final List<String> sortedKeys = new ArrayList<>(container.keySet());
			Collections.sort(sortedKeys);
			for (final String id : sortedKeys) {
				// Take each id that equals the target id, or that starts with the target id and '#'
				final boolean match = id.equals(dependency.getName()) || id.startsWith(dependency.getName() + '#');
				if (match) {
					final Object injected = container.resolve(id, Object.class);
					Assertion.check().isTrue(dependency.getType().isAssignableFrom(injected.getClass()), "type of {0} is incorrect ; expected : {1}", id, dependency.getType().getName());
					list.add(injected);
				}
			}
			return Collections.unmodifiableList(list);
		}
		//-----
		final Object value = container.resolve(dependency.getName(), dependency.getType());
		Assertion.check()
				.isNotNull(value, "No component found for {0} of type {1}", dependency.getName(), dependency.getType());
		//-----
		return value;
	}

}
