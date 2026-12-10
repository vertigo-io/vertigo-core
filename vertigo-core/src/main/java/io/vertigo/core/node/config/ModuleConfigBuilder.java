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

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.Builder;
import io.vertigo.core.node.component.Amplifier;
import io.vertigo.core.node.component.Component;
import io.vertigo.core.node.component.Connector;
import io.vertigo.core.node.component.Plugin;
import io.vertigo.core.node.component.amplifier.AmplifierMethod;
import io.vertigo.core.node.component.aspect.Aspect;
import io.vertigo.core.node.definition.DefinitionProvider;
import io.vertigo.core.param.Param;

/**
 * - the builder refuses the module name "boot", in lower or upper case
 *
 * @author npiedeloup, pchretien
 */
public final class ModuleConfigBuilder implements Builder<ModuleConfig> {
	private final String myName;

	private final List<ComponentConfig> myComponentConfigs = new ArrayList<>();
	private final List<AmplifierConfig> myAmplifierConfigs = new ArrayList<>();
	private final List<PluginConfig> myPluginConfigs = new ArrayList<>();
	private final List<ConnectorConfig> myConnectorConfigs = new ArrayList<>();
	private final List<AspectConfig> myAspectConfigs = new ArrayList<>();
	private final List<AmplifierMethodConfig> myAmplifierMethodConfigs = new ArrayList<>();
	private final List<DefinitionProviderConfig> myDefinitionProviderConfigs = new ArrayList<>();

	ModuleConfigBuilder(final String name) {
		Assertion.check()
				.isFalse("boot".equalsIgnoreCase(name), "boot is a reserved name")
				.isNotBlank(name);
		//-----
		myName = name;
	}

	/**
	 * The aspect applies only to the components of the next modules, not to the components of this module.
	 */
	public ModuleConfigBuilder addAspect(final Class<? extends Aspect> implClass) {
		Assertion.check().isNotNull(implClass);
		//---
		myAspectConfigs.add(new AspectConfig(implClass));
		return this;
	}

	/**
	 * The amplifier method applies only to the amplifiers of the next modules, not to the amplifiers of this module.
	 */
	public ModuleConfigBuilder addAmplifierMethod(final Class<? extends AmplifierMethod> proxyMethodClass) {
		Assertion.check().isNotNull(proxyMethodClass);
		//---
		myAmplifierMethodConfigs.add(new AmplifierMethodConfig(proxyMethodClass));
		return this;
	}

	public ModuleConfigBuilder addDefinitionProvider(final DefinitionProviderConfig definitionProviderConfig) {
		Assertion.check()
				.isNotNull(definitionProviderConfig);
		//-----
		myDefinitionProviderConfigs.add(definitionProviderConfig);
		return this;
	}

	public ModuleConfigBuilder addDefinitionProvider(final Class<? extends DefinitionProvider> definitionProviderClass, final Param... params) {
		Assertion.check()
				.isNotNull(definitionProviderClass)
				.isNotNull(params);
		//-----
		myDefinitionProviderConfigs.add(
				DefinitionProviderConfig.builder(definitionProviderClass)
						.addAllParams(params)
						.build());
		return this;
	}

	public ModuleConfigBuilder addAmplifier(final Class<? extends Amplifier> apiClass, final Param... params) {
		Assertion.check()
				.isNotNull(apiClass)
				.isNotNull(params);
		//---
		final AmplifierConfig amplifierConfig = new AmplifierConfig(apiClass, Arrays.asList(params));
		myAmplifierConfigs.add(amplifierConfig);
		return this;
	}

	public ModuleConfigBuilder addComponent(final Class<? extends Component> implClass, final Param... params) {
		Assertion.check()
				.isNotNull(implClass)
				.isNotNull(params);
		//---
		final ComponentConfig componentConfig = ComponentConfig.of(implClass, params);
		return addComponent(componentConfig);
	}

	public ModuleConfigBuilder addComponent(final Class<? extends Component> apiClass, final Class<? extends Component> implClass, final Param... params) {
		Assertion.check()
				.isNotNull(apiClass)
				.isNotNull(implClass)
				.isNotNull(params);
		//---
		final ComponentConfig componentConfig = ComponentConfig.of(apiClass, implClass, params);
		return addComponent(componentConfig);
	}

	public ModuleConfigBuilder addComponent(final ComponentConfig componentConfig) {
		Assertion.check()
				.isNotNull(componentConfig);
		//---
		myComponentConfigs.add(componentConfig);
		return this;
	}

	/**
	 * The api of the plugin is the first interface of the impl that extends {@link Plugin} directly.
	 */
	public ModuleConfigBuilder addPlugin(final Class<? extends Plugin> pluginImplClass, final Param... params) {
		return addPlugin(pluginImplClass, Arrays.asList(params));
	}

	public ModuleConfigBuilder addPlugin(final Class<? extends Plugin> pluginImplClass, final List<Param> params) {
		Assertion.check()
				.isNotNull(pluginImplClass)
				.isNotNull(params);
		//---
		return addPlugin(ConfigUtil.getPluginApi(pluginImplClass), pluginImplClass, params);
	}

	public ModuleConfigBuilder addPlugin(final Class<? extends Plugin> pluginApiClass, final Class<? extends Plugin> pluginImplClass, final List<Param> params) {
		Assertion.check()
				.isNotNull(pluginApiClass)
				.isNotNull(pluginImplClass)
				.isNotNull(params);
		//---
		myPluginConfigs.add(new PluginConfig(pluginApiClass, pluginImplClass, params));
		return this;
	}

	/**
	 * The api of the connector is the first interface of the impl that extends {@link Connector} directly, if there is one.
	 */
	public ModuleConfigBuilder addConnector(final Class<? extends Connector> connectorImplClass, final Param... params) {
		Assertion.check()
				.isNotNull(connectorImplClass)
				.isNotNull(params);
		//---
		myConnectorConfigs.add(
				new ConnectorConfig(
						ConfigUtil.getConnectorApiOpt(connectorImplClass),
						connectorImplClass,
						Arrays.asList(params)));
		return this;
	}

	@Override
	public ModuleConfig build() {
		return new ModuleConfig(
				myName,
				myDefinitionProviderConfigs,
				myComponentConfigs,
				myPluginConfigs,
				myConnectorConfigs,
				myAmplifierConfigs,
				myAspectConfigs,
				myAmplifierMethodConfigs);
	}

}
