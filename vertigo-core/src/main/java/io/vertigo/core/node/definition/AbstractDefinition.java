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

import io.vertigo.core.lang.Assertion;

/**
 * Base class of a {@link Definition}: it builds the {@link DefinitionId} from the name and from {@link DefinitionPrefix}.
 *
 * @author pchretien
 */
public abstract class AbstractDefinition<D extends Definition> implements Definition {
	private final DefinitionId<D> definitionId;

	/**
	 * The class must carry {@link DefinitionPrefix}, and the name must start with this prefix.
	 * After the prefix, the name continues in UpperCamelCase: 3 to 61 letters and digits in total.
	 * An optional suffix can follow: '$', then 3 to 61 letters and digits in lowerCamelCase.
	 */
	protected AbstractDefinition(final String name) {
		Assertion.check().isNotBlank(name);
		//---
		this.definitionId = new DefinitionId(name, this);
	}

	@Override
	public final DefinitionId<D> id() {
		return definitionId;
	}
}
