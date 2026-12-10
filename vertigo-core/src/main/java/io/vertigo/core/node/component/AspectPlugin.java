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
package io.vertigo.core.node.component;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import io.vertigo.core.node.component.aspect.Aspect;

/**
 * The plugin that wraps a component in a proxy, so the aspects run around its methods.
 *
 * @author pchretien
 */
public interface AspectPlugin extends Plugin {

	/**
	 * In the proxy, a call to a method of joinPoints runs its aspects, in the order of the list, then the method.
	 * A call to another method goes directly to the instance.
	 */
	<C extends CoreComponent> C wrap(final C instance, Map<Method, List<Aspect>> joinPoints);

	/**
	 * Gives the instance inside the proxy.
	 * A component that is not a proxy comes back unchanged.
	 */
	<C extends CoreComponent> C unwrap(final C component);
}
