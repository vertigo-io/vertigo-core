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

import java.util.List;

import io.vertigo.core.node.config.DefinitionResourceConfig;

/**
 * Gives definitions to the node, when the node starts.
 * - a module declares a definition provider in its config, or a component implements this interface
 *
 * @author pchretien
 */
public interface DefinitionProvider {

	/**
	 * Gives one supplier for each new definition.
	 * The node calls each supplier in the order of the list, and registers its definition at once.
	 * So a supplier can resolve the definitions that the node registered before it.
	 */
	List<DefinitionSupplier> get(final DefinitionSpace definitionSpace);

	/**
	 * The node calls this method for each resource that the config gives to this provider, before {@link #get(DefinitionSpace)}.
	 * Does nothing by default.
	 */
	default void addDefinitionResourceConfig(final DefinitionResourceConfig definitionResourceConfig) {
		// nothing by default
	}

}
