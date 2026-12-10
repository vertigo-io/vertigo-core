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
package io.vertigo.core.node.component.loader;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.component.aspect.Aspect;
import io.vertigo.core.node.component.aspect.AspectAnnotation;

/**
 * Finds the aspects of each public method of a component, from the annotations that carry {@link AspectAnnotation}.
 * - an annotation on a method applies to this method
 * - an annotation on the class applies to each method, except the methods of Object
 * - the aspects of the method come before the aspects of the class
 * - an annotation with no registered aspect makes the call fail
 *
 * @author pchretien
 */
final class ComponentAspectUtil {
	private ComponentAspectUtil() {
		//
	}

	/**
	 * @return the aspects of each method, in the order in which they run. A method with no aspect is not in the map.
	 */
	static Map<Method, List<Aspect>> createAspectsByMethod(
			final Class<?> implClass,
			final Collection<Aspect> aspects) {
		Assertion.check()
				.isNotNull(implClass)
				.isNotNull(aspects);
		//-----
		//1 - The annotations of the class
		final List<Aspect> classBasedInterceptors = Stream.of(implClass.getAnnotations())
				// Keep the annotations that carry @AspectAnnotation
				.filter(annotation -> annotation.annotationType().isAnnotationPresent(AspectAnnotation.class))
				// Find the aspect of each annotation
				.map(annotation -> findAspect(annotation, aspects))
				.toList();

		//2 - The annotations of each method
		final Map<Method, List<Aspect>> joinPoints = new HashMap<>();
		for (final Method method : implClass.getMethods()) {
			final List<Aspect> methodBasedInterceptors = Stream.of(method.getAnnotations())
					// Keep the annotations that carry @AspectAnnotation
					.filter(annotation -> annotation.annotationType().isAnnotationPresent(AspectAnnotation.class))
					// Find the aspect of each annotation
					.map(annotation -> findAspect(annotation, aspects))
					.collect(Collectors.toList());

			if (!classBasedInterceptors.isEmpty()
					&& !Object.class.equals(method.getDeclaringClass())) {
				// Add the aspects of the class, except on the methods of Object
				methodBasedInterceptors.addAll(classBasedInterceptors);
			}
			if (!methodBasedInterceptors.isEmpty()) {
				// The method has at least one aspect
				joinPoints.put(method, methodBasedInterceptors);
			}
		}
		return joinPoints;

	}

	private static Aspect findAspect(final Annotation annotation, final Collection<Aspect> aspects) {
		Assertion.check()
				.isNotNull(annotation)
				.isNotNull(aspects);
		// --
		return aspects
				.stream()
				.filter(aspect -> annotation.annotationType().equals(aspect.getAnnotationType()))
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException("An aspect may be missing : Unresolved methods join points on aspect : " + annotation));

	}

}
