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
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.component.Amplifier;
import io.vertigo.core.node.component.CoreComponent;
import io.vertigo.core.node.component.amplifier.AmplifierMethod;
import io.vertigo.core.node.component.amplifier.AmplifierMethodAnnotation;
import io.vertigo.core.node.component.aspect.Aspect;
import io.vertigo.core.node.component.aspect.AspectMethodInvocation;

/**
 * Creates the proxy of an {@link Amplifier}.
 * - an annotation on the method, or else on the interface, selects the amplifier method
 * - each method declared in the interface needs an amplifier method, or the creation fails
 * - a call runs the aspects of the method first, then the amplifier method
 *
 * @author pchretien
 */
final class AmplifierFactory {

	private AmplifierFactory() {
		// The class has only static methods.
	}

	static <C extends Amplifier> C createAmplifier(
			final Class<C> intf,
			final List<AmplifierMethod> proxyMethods,
			final Map<Method, List<Aspect>> joinPoints) {
		Assertion.check()
				.isNotNull(intf)
				.isTrue(intf.isInterface(), "only interface can be amplified")
				.isNotNull(proxyMethods)
				.isNotNull(joinPoints);
		//---
		final InvocationHandler handler = new MyInvocationHandler(intf, proxyMethods, joinPoints);
		return (C) java.lang.reflect.Proxy.newProxyInstance(
				Thread.currentThread().getContextClassLoader(),
				new Class[] { intf },
				handler);
	}

	private static final class MyInvocationHandler implements InvocationHandler {
		private final Map<Method, AmplifierMethod> proxyMethodsByMethod;
		private final Map<Method, List<Aspect>> aspectsByMethod;

		MyInvocationHandler(
				final Class<? extends CoreComponent> intf,
				final List<AmplifierMethod> proxyMethods,
				final Map<Method, List<Aspect>> aspectsByMethod) {
			Assertion.check()
					.isNotNull(proxyMethods);
			//---
			proxyMethodsByMethod = Arrays.stream(intf.getDeclaredMethods())
					.collect(Collectors.toMap(Function.identity(),
							method -> findProxyMethod(method, proxyMethods)));
			this.aspectsByMethod = aspectsByMethod;
		}

		@Override
		public Object invoke(
				final Object instance,
				final Method method,
				final Object[] args) throws Throwable {
			Assertion.check()
					.isNotNull(instance)
					.isNotNull(method);
			//---
			return new MyMethodInvocation(method,
					aspectsByMethod.getOrDefault(method, Collections.emptyList()),
					proxyMethodsByMethod.get(method))
							.proceed(args);
		}
	}

	private static AmplifierMethod findProxyMethod(
			final Method method,
			final List<AmplifierMethod> proxyMethods) {
		final Annotation annotation = Stream.concat(
				Arrays.stream(method.getAnnotations()),
				Arrays.stream(method.getDeclaringClass().getAnnotations()))
				.filter(a -> a.annotationType().isAnnotationPresent(AmplifierMethodAnnotation.class))
				.findFirst()
				.orElseThrow(() -> new IllegalStateException("No way to find a proxy annotation on method : " + method));

		return proxyMethods
				.stream()
				.filter(p -> annotation.annotationType().equals(p.getAnnotationType()))
				.findFirst()
				.orElseThrow(() -> new IllegalStateException("No way to find a proxyMethod for this method : " + method));
	}

	private static final class MyMethodInvocation implements AspectMethodInvocation {
		private final List<Aspect> aspects;
		private final Method method;
		private int index;
		private final AmplifierMethod proxyMethod;

		private MyMethodInvocation(
				final Method method,
				final List<Aspect> aspects,
				final AmplifierMethod amplifierMethod) {
			Assertion.check()
					.isNotNull(method)
					.isNotNull(aspects)
					.isNotNull(amplifierMethod);
			//-----
			this.method = method;
			this.aspects = aspects;
			this.proxyMethod = amplifierMethod;
		}

		@Override
		public Object proceed(final Object[] args) {
			if (index < aspects.size()) {
				return aspects.get(index++).invoke(args, this);
			}
			return proxyMethod.invoke(method, args);
		}

		@Override
		public Method getMethod() {
			return method;
		}
	}
}
