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
import java.util.Optional;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.ListBuilder;
import io.vertigo.core.lang.json.JsonExclude;
import io.vertigo.core.node.component.AspectPlugin;

/**
 * The config of the boot: the node registers these components first, before the components of the modules.
 *
 * @author pchretien
 *
 * @param logConfigOpt the log4j config: when it is empty, the node does not change the log config
 * @param aspectPlugin the AOP engine that wraps a component with its aspects
 * @param isVerbose true to print the config when the node starts
 */
public record BootConfig(
		Optional<LogConfig> logConfigOpt,
		List<ComponentConfig> componentConfigs,
		List<PluginConfig> pluginConfigs,
		@JsonExclude AspectPlugin aspectPlugin,
		boolean isVerbose) {

	public BootConfig {
		Assertion.check()
				.isNotNull(logConfigOpt)
				.isNotNull(componentConfigs)
				.isNotNull(pluginConfigs)
				.isNotNull(aspectPlugin);
		//-----
		componentConfigs = List.copyOf(componentConfigs);
		pluginConfigs = List.copyOf(pluginConfigs);
	}

	public static BootConfigBuilder builder() {
		return new BootConfigBuilder();
	}

	/**
	 * Gives the components and plugins of the boot, each with its id.
	 */
	public List<CoreComponentConfig> coreComponentConfigs() {
		return new ListBuilder<CoreComponentConfig>()
				.addAll(ConfigUtil.buildComponentConfigs(componentConfigs))
				.addAll(ConfigUtil.buildPluginsComponentConfigs(pluginConfigs))
				.build();
	}
}
