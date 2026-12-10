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

import io.vertigo.core.lang.Assertion;

/**
 * A {@link DefinitionProvider} that gives its definitions already created, in one list.
 *
 * @author pchretien
 */
public interface SimpleDefinitionProvider extends DefinitionProvider {

	@Override
	default List<DefinitionSupplier> get(final DefinitionSpace definitionSpace) {
		Assertion.check().isNotNull(definitionSpace);
		//---
		return provideDefinitions(definitionSpace)
				.stream()
				.map(definition -> (DefinitionSupplier) (dS) -> definition)
				.toList();
	}

	/**
	 * The definition space holds only the definitions that the node registered before this call.
	 * So the definitions of the list cannot resolve each other.
	 * The node registers them in the order of the list.
	 */
	List<? extends Definition> provideDefinitions(DefinitionSpace definitionSpace);

}
