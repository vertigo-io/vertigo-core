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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.Builder;
import io.vertigo.core.node.definition.DefinitionProvider;
import io.vertigo.core.param.Param;

/**
 * - each param name can appear once only, else build fails
 *
 * @author mlaroche
 */
public final class DefinitionProviderConfigBuilder implements Builder<DefinitionProviderConfig> {
	private final Class<? extends DefinitionProvider> myClass;

	private final List<DefinitionResourceConfig> myDefinitionResourceConfigs = new ArrayList<>();
	private final List<Param> myParams = new ArrayList<>();

	DefinitionProviderConfigBuilder(final Class<? extends DefinitionProvider> definitionProviderClass) {
		Assertion.check()
				.isNotNull(definitionProviderClass);
		//-----
		myClass = definitionProviderClass;
	}

	public DefinitionProviderConfigBuilder addDefinitionResource(final String resourceType, final String resourcePath) {
		Assertion.check()
				.isNotBlank(resourceType)
				.isNotNull(resourcePath);
		//-----
		myDefinitionResourceConfigs.add(new DefinitionResourceConfig(resourceType, resourcePath));
		return this;
	}

	public DefinitionProviderConfigBuilder addAllParams(final Param... params) {
		Assertion.check()
				.isNotNull(params);
		//-----
		myParams.addAll(Arrays.asList(params));
		return this;
	}

	public DefinitionProviderConfigBuilder addParam(final Param param) {
		Assertion.check()
				.isNotNull(param);
		//-----
		myParams.add(param);
		return this;
	}

	@Override
	public DefinitionProviderConfig build() {
		return new DefinitionProviderConfig(
				myClass,
				myParams
						.stream()
						.collect(Collectors.toMap(Param::name, Param::value)),
				myDefinitionResourceConfigs);
	}

}
