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
import java.util.Optional;

import io.vertigo.core.analytics.AnalyticsManager;
import io.vertigo.core.daemon.DaemonManager;
import io.vertigo.core.impl.analytics.AnalyticsConnectorPlugin;
import io.vertigo.core.impl.analytics.AnalyticsManagerImpl;
import io.vertigo.core.impl.daemon.DaemonManagerImpl;
import io.vertigo.core.impl.locale.LocaleManagerImpl;
import io.vertigo.core.impl.param.ParamManagerImpl;
import io.vertigo.core.impl.resource.ResourceManagerImpl;
import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.Builder;
import io.vertigo.core.locale.LocaleManager;
import io.vertigo.core.node.component.AspectPlugin;
import io.vertigo.core.node.component.Component;
import io.vertigo.core.node.component.Plugin;
import io.vertigo.core.param.Param;
import io.vertigo.core.param.ParamManager;
import io.vertigo.core.plugins.analytics.log.SmartLoggerAnalyticsConnectorPlugin;
import io.vertigo.core.plugins.analytics.log.SocketLoggerAnalyticsConnectorPlugin;
import io.vertigo.core.plugins.component.aop.bytebuddy.ByteBuddyAspectPlugin;
import io.vertigo.core.resource.ResourceManager;

/**
 * - build adds the ResourceManager, the ParamManager, the DaemonManager and the AnalyticsManager
 * - call build once only: each call adds these components again
 *
 * @author npiedeloup, pchretien
 */
public final class BootConfigBuilder implements Builder<BootConfig> {
	private Optional<LogConfig> myLogConfigOpt = Optional.empty(); //by default
	private boolean myVerbose;
	private AspectPlugin myAopPlugin = new ByteBuddyAspectPlugin(); //By default
	private final List<ComponentConfig> myComponentConfigs = new ArrayList<>();
	private final List<PluginConfig> myPluginConfigs = new ArrayList<>();

	BootConfigBuilder() {
	}

	/**
	 * Adds the LocaleManager. The first locale is the default locale. The default zone is the zone of the system.
	 *
	 * @param locales the locales separated by commas, each in the format language[_COUNTRY[_variant]], for example "fr_FR,en"
	 */
	public BootConfigBuilder withLocales(final String locales) {
		Assertion.check().isNotBlank(locales);
		//---
		addComponent(
				LocaleManager.class,
				LocaleManagerImpl.class,
				Param.of("locales", locales));
		return this;
	}

	/**
	 * Adds the LocaleManager. The first locale is the default locale.
	 *
	 * @param locales the locales separated by commas, each in the format language[_COUNTRY[_variant]], for example "fr_FR,en"
	 * @param defaultZoneId a ZoneId, for example "Europe/Paris"
	 */
	public BootConfigBuilder withLocalesAndDefaultZoneId(final String locales, final String defaultZoneId) {
		Assertion.check()
				.isNotBlank(locales)
				.isNotBlank(defaultZoneId);
		//---
		addComponent(
				LocaleManager.class,
				LocaleManagerImpl.class,
				Param.of("locales", locales),
				Param.of("defaultZoneId", defaultZoneId));
		return this;
	}

	public BootConfigBuilder withLogConfig(final LogConfig logConfig) {
		Assertion.check()
				.isNotNull(logConfig);
		//-----
		myLogConfigOpt = Optional.of(logConfig);
		return this;
	}

	/**
	 * The node prints its config when it starts.
	 */
	public BootConfigBuilder verbose() {
		myVerbose = true;
		return this;
	}

	/**
	 * Replaces the default AOP engine, {@link ByteBuddyAspectPlugin}.
	 */
	public BootConfigBuilder withAopEngine(final AspectPlugin aopPlugin) {
		Assertion.check()
				.isNotNull(aopPlugin);
		//-----
		myAopPlugin = aopPlugin;
		return this;
	}

	@Feature("analytics.socketLoggerConnector")
	public BootConfigBuilder withSocketLoggerAnalyticsConnector(final Param... params) {
		addPlugin(SocketLoggerAnalyticsConnectorPlugin.class, params);
		return this;

	}

	@Feature("analytics.smartLoggerConnector")
	public BootConfigBuilder withSmartLoggerAnalyticsConnector(final Param... params) {
		addPlugin(SmartLoggerAnalyticsConnectorPlugin.class, params);
		return this;

	}

	public BootConfigBuilder addAnalyticsConnectorPlugin(final Class<? extends AnalyticsConnectorPlugin> analyticsConnectorPluginClass, final Param... params) {
		Assertion.check()
				.isNotNull(analyticsConnectorPluginClass)
				.isNotNull(params);
		//---
		return addPlugin(analyticsConnectorPluginClass, params);
	}

	private BootConfigBuilder addComponent(final Class<? extends Component> apiClass, final Class<? extends Component> implClass, final Param... params) {
		final ComponentConfig componentConfig = ComponentConfig.of(apiClass, implClass, params);
		myComponentConfigs.add(componentConfig);
		return this;
	}

	/**
	 * The api of the plugin is the first interface of the impl that extends {@link Plugin} directly.
	 */
	public BootConfigBuilder addPlugin(final Class<? extends Plugin> pluginImplClass, final Param... params) {
		Assertion.check()
				.isNotNull(pluginImplClass)
				.isNotNull(params);
		//---
		return addPlugin(new PluginConfig(ConfigUtil.getPluginApi(pluginImplClass), pluginImplClass, Arrays.asList(params)));
	}

	public BootConfigBuilder addPlugin(final PluginConfig pluginConfig) {
		Assertion.check()
				.isNotNull(pluginConfig);
		//---
		myPluginConfigs.add(pluginConfig);
		return this;
	}

	@Override
	public BootConfig build() {
		addComponent(ResourceManager.class, ResourceManagerImpl.class)
				.addComponent(ParamManager.class, ParamManagerImpl.class)
				.addComponent(DaemonManager.class, DaemonManagerImpl.class)
				.addComponent(AnalyticsManager.class, AnalyticsManagerImpl.class);

		return new BootConfig(
				myLogConfigOpt,
				myComponentConfigs,
				myPluginConfigs,
				myAopPlugin,
				myVerbose);
	}

}
