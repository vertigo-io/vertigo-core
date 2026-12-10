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
package io.vertigo.core.impl.locale;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.locale.LocaleMessageKey;
import io.vertigo.core.node.definition.AbstractDefinition;
import io.vertigo.core.node.definition.DefinitionPrefix;

/**
 * Links a resource bundle to its message keys.
 * - when the {@link LocaleManagerImpl} starts, it adds the messages of each definition
 *
 * @author pchretien
 */
@DefinitionPrefix(LocaleResourceDefinition.PREFIX)
public final class LocaleResourceDefinition extends AbstractDefinition<LocaleResourceDefinition> {
	public static final String PREFIX = "LocalResource";

	private final String baseName;
	private final LocaleMessageKey[] keys;

	/**
	 * The base name of the bundle is the canonical name of the enum.
	 * So the properties files of the bundle are in the package of the enum.
	 */
	public <E extends Enum<E> & LocaleMessageKey> LocaleResourceDefinition(final Class<E> resourceClass) {
		super(buildName(resourceClass));
		Assertion.check()
				.isNotNull(resourceClass);
		baseName = resourceClass.getCanonicalName();
		keys = resourceClass.getEnumConstants();
	}

	/**
	 * @param name the name starts with {@link #PREFIX}
	 * @param baseName the base name of the resource bundle, as in io.vertigo.MyResources
	 */
	public LocaleResourceDefinition(final String name, final String baseName, final LocaleMessageKey[] keys) {
		super(name);
		Assertion.check()
				.isNotBlank(baseName)
				.isNotNull(keys);
		this.baseName = baseName;
		this.keys = keys;
	}

	// the hash code avoids a clash between two enums with the same simple name
	private static String buildName(final Class<?> resourceClass) {
		return PREFIX + resourceClass.getSimpleName()
				+ "$h" + Integer.toHexString(resourceClass.hashCode());
	}

	public String getBaseName() {
		return baseName;
	}

	public LocaleMessageKey[] getKeys() {
		return keys;
	}
}
