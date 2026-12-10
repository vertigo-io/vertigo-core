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
package io.vertigo.core.node.config;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.Builder;
import io.vertigo.core.node.component.Plugin;
import io.vertigo.core.param.Param;

/**
 * The base class of a module made of features, that a YAML config can declare.
 * - each method annotated with {@link Feature} adds one feature to the module
 * - to appear in a YAML config, the subclass needs a public constructor without argument
 *
 * @author pchretien
 *
 * @param <F> the type of the subclass, that addPlugin returns
 */
public abstract class Features<F> implements Builder<ModuleConfig> {
	private final ModuleConfigBuilder moduleConfigBuilder;

	protected Features(final String name) {
		moduleConfigBuilder = ModuleConfig.builder(name);
	}

	/**
	 * Adds what the module always contains, whatever the features. Each call to build calls it.
	 */
	protected abstract void buildFeatures();

	protected final ModuleConfigBuilder getModuleConfigBuilder() {
		return moduleConfigBuilder;
	}

	public final F addPlugin(final Class<? extends Plugin> pluginImplClass, final Param... params) {
		Assertion.check()
				.isNotNull(pluginImplClass)
				.isNotNull(params);
		//---
		moduleConfigBuilder.addPlugin(pluginImplClass, params);
		return (F) this;
	}

	@Override
	public final ModuleConfig build() {
		buildFeatures();
		return moduleConfigBuilder.build();
	}

}
