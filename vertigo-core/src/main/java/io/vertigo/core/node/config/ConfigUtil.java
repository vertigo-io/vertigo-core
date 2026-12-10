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
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.component.Connector;
import io.vertigo.core.node.component.Plugin;
import io.vertigo.core.node.component.di.DIAnnotationUtil;
import io.vertigo.core.util.ClassUtil;

/**
 * Turns the configs of a module into {@link CoreComponentConfig}, and gives an id to each component.
 *
 * @author pchretien
 */
final class ConfigUtil {
	private ConfigUtil() {
		//
	}

	/**
	 * The id of a plugin comes from its api.
	 * - the first plugin of an api gets the simple name of the api, with a lowercase first letter
	 * - each next plugin of the same api gets this id, then '#' and a counter
	 * - the counter starts at 1
	 * - all the apis of the list share the same counter
	 */
	static List<CoreComponentConfig> buildPluginsComponentConfigs(final List<PluginConfig> pluginConfigs) {
		Assertion.check()
				.isNotNull(pluginConfigs);
		//---
		final List<CoreComponentConfig> componentConfigs = new ArrayList<>();
		final Set<String> pluginTypes = new HashSet<>();

		int index = 1;
		for (final PluginConfig pluginConfig : pluginConfigs) {
			final String pluginType = DIAnnotationUtil.buildId(pluginConfig.apiClass());
			final boolean added = pluginTypes.add(pluginType);
			final String id;
			if (added) {
				id = pluginType;
			} else {
				id = pluginType + '#' + index;
				index++;
			}

			final CoreComponentConfig componentConfig = CoreComponentConfig.createPlugin(id, pluginConfig.implClass(), pluginConfig.params());
			componentConfigs.add(componentConfig);
		}
		return componentConfigs;
	}

	/**
	 * The id of a connector comes from its api, else from its impl.
	 * Two connectors with the same id get a suffix, as in {@link #buildPluginsComponentConfigs(List)}.
	 */
	static List<CoreComponentConfig> buildConnectorsComponentConfigs(final List<ConnectorConfig> connectorConfigs) {
		Assertion.check()
				.isNotNull(connectorConfigs);
		//---
		final List<CoreComponentConfig> componentConfigs = new ArrayList<>();
		final Set<String> connectorTypes = new HashSet<>();

		int index = 1;
		for (final ConnectorConfig connectorConfig : connectorConfigs) {
			final String connectorType = DIAnnotationUtil.buildId(
					connectorConfig.apiClassOpt()
							.orElseGet(connectorConfig::implClass));

			final boolean added = connectorTypes.add(connectorType);
			final String id;
			if (added) {
				id = connectorType;
			} else {
				id = connectorType + '#' + index;
				index++;
			}

			final CoreComponentConfig componentConfig = CoreComponentConfig.createConnector(id, connectorConfig.implClass(), connectorConfig.params());
			componentConfigs.add(componentConfig);
		}
		return componentConfigs;
	}

	static List<CoreComponentConfig> buildComponentConfigs(final List<ComponentConfig> componentConfigs) {
		Assertion.check()
				.isNotNull(componentConfigs);
		//---
		final List<CoreComponentConfig> coreComponentConfigs = new ArrayList<>();
		for (final ComponentConfig componentConfig : componentConfigs) {
			//By convention, the id is the simple name of the api, else of the impl, with a lowercase first letter
			final String id = DIAnnotationUtil.buildId(
					componentConfig.apiClassOpt()
							.orElseGet(componentConfig::implClass));

			final CoreComponentConfig coreComponentConfig = CoreComponentConfig.createComponent(id,
					componentConfig.apiClassOpt(),
					componentConfig.implClass(),
					componentConfig.params());
			coreComponentConfigs.add(coreComponentConfig);
		}
		return coreComponentConfigs;
	}

	private static <C> Optional<Class<? extends C>> getApiOpt(final Class<? extends C> implClass, final Class<C> superApi) {
		Assertion.check()
				.isNotNull(implClass);
		//---
		//The api is the first interface of the impl that extends superApi directly.
		for (final Class intf : ClassUtil.getAllInterfaces(implClass)) {
			if (Arrays.asList(intf.getInterfaces()).contains(superApi)) {
				return Optional.of(intf);
			}
		}
		return Optional.empty();
	}

	/**
	 * The api of a connector is the first interface of the impl that extends {@link Connector} directly.
	 *
	 * @return empty when the impl has no such interface
	 */
	static Optional<Class<? extends Connector>> getConnectorApiOpt(final Class<? extends Connector> implClass) {
		return getApiOpt(implClass, Connector.class);
	}

	/**
	 * The api of a plugin is the first interface of the impl that extends {@link Plugin} directly.
	 * The impl must have one, else this method throws an IllegalArgumentException.
	 */
	static Class<? extends Plugin> getPluginApi(final Class<? extends Plugin> implClass) {
		return getApiOpt(implClass, Plugin.class)
				.orElseThrow(() -> new IllegalArgumentException("A plugin impl must extend an interface that defines its api: " + implClass));
	}

	static List<CoreComponentConfig> buildAmplifiersComponentConfigs(final List<AmplifierConfig> amplifierConfigs) {
		Assertion.check()
				.isNotNull(amplifierConfigs);
		//---
		final List<CoreComponentConfig> componentConfigs = new ArrayList<>();
		for (final AmplifierConfig amplifierConfig : amplifierConfigs) {
			final String id = DIAnnotationUtil.buildId(amplifierConfig.apiClass());
			final CoreComponentConfig coreComponentConfig = CoreComponentConfig.createAmplifier(id, amplifierConfig.apiClass(), amplifierConfig.params());
			componentConfigs.add(coreComponentConfig);
		}
		return componentConfigs;
	}
}
