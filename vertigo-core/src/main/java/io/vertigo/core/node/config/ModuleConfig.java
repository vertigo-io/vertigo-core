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

import java.util.List;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.ListBuilder;

/**
 * A named group of components, aspects, amplifier methods and definition providers.
 *
 * @author npiedeloup, pchretien
 */
public record ModuleConfig(
		String name,
		List<DefinitionProviderConfig> definitionProviderConfigs,
		List<ComponentConfig> componentConfigs,
		List<PluginConfig> pluginConfigs,
		List<ConnectorConfig> connectorConfigs,
		List<AmplifierConfig> amplifierConfigs,
		List<AspectConfig> aspectConfigs,
		List<AmplifierMethodConfig> amplifierMethodConfigs) {

	public ModuleConfig {
		Assertion.check()
				.isNotBlank(name)
				.isNotNull(definitionProviderConfigs)
				.isNotNull(componentConfigs)
				.isNotNull(pluginConfigs)
				.isNotNull(connectorConfigs)
				.isNotNull(amplifierConfigs)
				.isNotNull(aspectConfigs)
				.isNotNull(amplifierMethodConfigs);
		//-----
		definitionProviderConfigs = List.copyOf(definitionProviderConfigs);
		componentConfigs = List.copyOf(componentConfigs);
		pluginConfigs = List.copyOf(pluginConfigs);
		connectorConfigs = List.copyOf(connectorConfigs);
		amplifierConfigs = List.copyOf(amplifierConfigs);
		aspectConfigs = List.copyOf(aspectConfigs);
		amplifierMethodConfigs = List.copyOf(amplifierMethodConfigs);
	}

	/**
	 * The name "boot" is reserved, in lower or upper case.
	 */
	public static ModuleConfigBuilder builder(final String name) {
		return new ModuleConfigBuilder(name);
	}

	/**
	 * Gives the components, plugins, connectors and amplifiers of the module, each with its id.
	 */
	public List<CoreComponentConfig> getComponentConfigs() {
		return new ListBuilder<CoreComponentConfig>()
				.addAll(ConfigUtil.buildComponentConfigs(componentConfigs()))
				.addAll(ConfigUtil.buildPluginsComponentConfigs(pluginConfigs()))
				.addAll(ConfigUtil.buildConnectorsComponentConfigs(connectorConfigs()))
				.addAll(ConfigUtil.buildAmplifiersComponentConfigs(amplifierConfigs()))
				.build();
	}

	@Override
	public String toString() {
		return name;
	}
}
