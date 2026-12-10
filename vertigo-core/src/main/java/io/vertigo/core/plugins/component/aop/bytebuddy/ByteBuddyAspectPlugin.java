/*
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
package io.vertigo.core.plugins.component.aop.bytebuddy;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Map;

import org.objenesis.ObjenesisHelper;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.WrappedException;
import io.vertigo.core.node.component.AspectPlugin;
import io.vertigo.core.node.component.CoreComponent;
import io.vertigo.core.node.component.aspect.Aspect;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;
import net.bytebuddy.dynamic.scaffold.subclass.ConstructorStrategy;
import net.bytebuddy.implementation.InvocationHandlerAdapter;
import net.bytebuddy.matcher.ElementMatchers;

/**
 * {@link AspectPlugin} with ByteBuddy: it wraps a component in a proxy that is a subclass of the component.
 * - the proxy does not implement the interfaces again, so it works with sealed interfaces
 * - no constructor of the component runs for the proxy
 * - a method with an aspect cannot be final
 *
 * @author pchretien
 */
public final class ByteBuddyAspectPlugin implements AspectPlugin {
	private static final String HANDLER_FIELD_NAME = "vertigo$handler";

	@Override
	public <C extends CoreComponent> C wrap(final C instance, final Map<Method, List<Aspect>> joinPoints) {
		Assertion.check()
				.isNotNull(instance)
				.isNotNull(joinPoints);
		//the proxy overrides each method of a join point: such a method cannot be final
		for (final Method method : joinPoints.keySet()) {
			Assertion.check()
					.isFalse(Modifier.isFinal(method.getModifiers()), "method '" + method.getName() + "' on '" + instance.getClass().getName() + "' can not be marked as final");
		}
		//-----
		final Class<? extends CoreComponent> implClass = instance.getClass();
		final ByteBuddyInvocationHandler handler = new ByteBuddyInvocationHandler(instance, joinPoints);

		try {
			//the proxy sends every call to the handler, which holds the real component, already injected
			//so the subclass has no constructor, and Objenesis makes the instance: no constructor of the component runs for the proxy
			final Class<? extends CoreComponent> proxyClass = new ByteBuddy()
					.subclass(implClass, ConstructorStrategy.Default.NO_CONSTRUCTORS)
					.defineField(HANDLER_FIELD_NAME, InvocationHandler.class, Modifier.PUBLIC)
					.method(ElementMatchers.any())
					.intercept(InvocationHandlerAdapter.toField(HANDLER_FIELD_NAME))
					.make()
					.load(implClass.getClassLoader(), ClassLoadingStrategy.Default.INJECTION)
					.getLoaded();

			final C proxyInstance = (C) ObjenesisHelper.newInstance(proxyClass);
			proxyClass.getField(HANDLER_FIELD_NAME).set(proxyInstance, handler);
			return proxyInstance;
		} catch (final Exception e) {
			throw WrappedException.wrap(e);
		}
	}

	@Override
	public <C extends CoreComponent> C unwrap(final C component) {
		if (isWrapped(component)) {
			return (C) getHandler(component).getInstance();
		}
		return component;
	}

	private static boolean isWrapped(final Object object) {
		Assertion.check()
				.isNotNull(object);
		// ---
		try {
			object.getClass().getField(HANDLER_FIELD_NAME);
			return true;
		} catch (final NoSuchFieldException e) {
			return false;
		}
	}

	private static ByteBuddyInvocationHandler getHandler(final Object proxy) {
		try {
			final InvocationHandler handler = (InvocationHandler) proxy.getClass().getField(HANDLER_FIELD_NAME).get(proxy);
			if (handler instanceof final ByteBuddyInvocationHandler byteBuddyHandler) {
				return byteBuddyHandler;
			}
			throw new IllegalArgumentException("the component " + proxy.getClass() + " is not unwrappable");
		} catch (final NoSuchFieldException | IllegalAccessException e) {
			throw new IllegalArgumentException("the component " + proxy.getClass() + " is not unwrappable", e);
		}
	}
}
