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
package io.vertigo.core.node.definition;

import java.util.Set;

/**
 * The space where the node registers all the definitions during the boot.
 * - the key of a definition is its name: the prefix, then the short name
 *
 * @author mlaroche, pchretien
 */
public interface DefinitionSpace {

	boolean contains(String name);

	/**
	 * Fails when no definition has this name, or when the definition is not of this class.
	 */
	<D extends Definition> D resolve(String name, Class<D> clazz);

	/**
	 * @return the concrete class of each definition
	 */
	Set<Class<? extends Definition>> getAllTypes();

	/**
	 * @return the definitions of this class or of its subclasses. The order is not guaranteed.
	 */
	<C extends Definition> Set<C> getAll(Class<C> clazz);
}
