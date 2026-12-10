/*
 * vertigo - application development platform
 *
 * Copyright (C) 2013-2026, Vertigo.io, team@vertigo.io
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
package io.vertigo.core.util;

import java.util.Collections;
import java.util.Optional;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.Node;
import io.vertigo.core.node.component.Activeable;
import io.vertigo.core.node.component.loader.ComponentSpaceLoader;

/**
 * Injects the components of the current node into an object that the node does not manage.
 *
 * @author pchretien
 */
public final class InjectorUtil {

	private InjectorUtil() {
		//Private
	}

	/**
	 * Creates an instance of clazz and injects into it the components of the component space of the current node.
	 * The node does not register this instance, so clazz must not implement {@link Activeable}.
	 * Throws a NullPointerException when no node is started.
	 */
	public static <T> T newInstance(final Class<T> clazz) {
		Assertion.check()
				.isNotNull(clazz)
				.isFalse(clazz.isAssignableFrom(Activeable.class), " {0} is an Activeable component and must be registered in the NodeConfig for creation at the application startup", clazz);
		//---
		return ComponentSpaceLoader.createInstance(
				clazz,
				Node.getNode().getComponentSpace(),
				Optional.empty(),
				Collections.emptyMap());
	}

	/**
	 * Injects the components of the component space of the current node into the fields that carry the Inject annotation.
	 * Throws a NullPointerException when no node is started.
	 */
	public static void injectMembers(final Object instance) {
		Assertion.check()
				.isNotNull(instance);
		//---
		ComponentSpaceLoader.injectMembers(
				instance,
				Node.getNode().getComponentSpace(),
				Optional.empty(),
				Collections.emptyMap());
	}

}
