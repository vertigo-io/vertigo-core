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

import jakarta.inject.Inject;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.util.StringUtil;

/**
 * Static methods for the injection: find the constructor to call, and build the id of a component.
 *
 * @author prahmoune
 */
public final class DIAnnotationUtil {
	private DIAnnotationUtil() {
		// The constructor is private: the class has only static methods.
	}

	/**
	 * The class must have exactly one public constructor.
	 * This constructor takes no argument, or carries {@link Inject}.
	 */
	static <T> Constructor<T> findInjectableConstructor(final Class<T> clazz) {
		Assertion.check().isNotNull(clazz);
		//-----
		final Constructor<T>[] constructors = (Constructor<T>[]) clazz.getConstructors();
		Assertion.check()
				.isNotNull(constructors, "No identifiable public constructor")
				.isTrue(constructors.length == 1, "Exactly one public constructor must be declared on {0}", clazz.getName())
				.isTrue(isInjectable(constructors[0]), "The public constructor of {0} must be annotated with @Inject or be empty", clazz.getName());
		//-----
		//There is exactly one constructor.
		return constructors[0];
	}

	private static boolean isInjectable(final Constructor<?> constructor) {
		return constructor.getParameterTypes().length == 0 || constructor.isAnnotationPresent(Inject.class);
	}

	/**
	 * The id is the simple name of the class, with a lower-case first letter.
	 */
	public static String buildId(final Class<?> clazz) {
		Assertion.check().isNotNull(clazz);
		//-----
		// By convention, the id comes from the simple name of the class.
		return StringUtil.first2LowerCase(clazz.getSimpleName());
	}

}
