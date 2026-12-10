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
package io.vertigo.core.node.component.loader;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.VSystemException;
import io.vertigo.core.node.component.Amplifier;
import io.vertigo.core.node.component.AspectPlugin;
import io.vertigo.core.node.component.Container;
import io.vertigo.core.node.component.CoreComponent;
import io.vertigo.core.node.component.amplifier.AmplifierMethod;
import io.vertigo.core.node.component.aspect.Aspect;
import io.vertigo.core.node.component.di.DIInjector;
import io.vertigo.core.node.component.di.DIReactor;
import io.vertigo.core.node.config.AmplifierMethodConfig;
import io.vertigo.core.node.config.AspectConfig;
import io.vertigo.core.node.config.CoreComponentConfig;
import io.vertigo.core.node.config.ModuleConfig;
import io.vertigo.core.param.ParamManager;

/**
 * Loads the components of the config into the component space, during the boot.
 * - the loader creates the components of a module in the order of their dependencies
 * - the loader wraps a component in a proxy when the component has aspects
 * - a plugin that no component of its module injects makes the boot fail
 *
 * @author pchretien
 */
public final class ComponentSpaceLoader {
	private final AspectPlugin aopPlugin;
	private final List<Aspect> aspects = new ArrayList<>();

	private final List<AmplifierMethod> proxyMethods = new ArrayList<>();
	private final ComponentSpaceWritable componentSpaceWritable;

	private ComponentSpaceLoader(final ComponentSpaceWritable componentSpaceWritable, final AspectPlugin aopPlugin) {
		Assertion.check()
				.isNotNull(componentSpaceWritable)
				.isNotNull(aopPlugin);
		//-----
		this.componentSpaceWritable = componentSpaceWritable;
		this.aopPlugin = aopPlugin;
	}

	public static ComponentSpaceLoader startLoading(final ComponentSpaceWritable componentSpaceWritable, final AspectPlugin aopPlugin) {
		return new ComponentSpaceLoader(componentSpaceWritable, aopPlugin);
	}

	public ComponentSpaceLoader loadBootComponents(final List<CoreComponentConfig> componentConfigs) {
		Assertion.check()
				.isNotNull(componentConfigs);
		//--
		registerComponents(Optional.empty(), "boot", componentConfigs);
		return this;
	}

	/**
	 * Registers the components, then the aspects and the amplifier methods of each module, in the order of the modules.
	 * So the aspects and the amplifier methods of a module apply only to the components of the next modules.
	 * The ParamManager must be a boot component.
	 */
	public ComponentSpaceLoader loadAllComponentsAndAspects(final List<ModuleConfig> moduleConfigs) {
		Assertion.check()
				.isNotNull(moduleConfigs);
		//-----
		final ParamManager paramManager = componentSpaceWritable.resolve(ParamManager.class);
		for (final ModuleConfig moduleConfig : moduleConfigs) {
			registerComponents(Optional.of(paramManager),
					moduleConfig.name(),
					moduleConfig.getComponentConfigs());
			registerAspects(moduleConfig.aspectConfigs());
			registerAmplifierMethods(moduleConfig.amplifierMethodConfigs());
		}
		return this;
	}

	private void registerComponents(final Optional<ParamManager> paramManagerOpt, final String moduleName, final List<CoreComponentConfig> componentConfigs) {
		Assertion.check()
				.isNotNull(paramManagerOpt)
				.isNotNull(moduleName)
				.isNotNull(componentConfigs);
		//---- Amplifier----
		componentConfigs
				.stream()
				.filter(CoreComponentConfig::isAmplifier)
				.forEach(componentConfig -> {
					final Amplifier component = createAmplifier(/*paramManagerOpt,*/ componentConfig);
					componentSpaceWritable.registerComponent(componentConfig.getId(), component);
				});

		//---- No proxy----
		final DIReactor reactor = new DIReactor();
		//0. Add the ids of the components that are already registered.
		for (final String id : componentSpaceWritable.keySet()) {
			reactor.addParent(id);
		}
		// The configs of the components, amplifiers excluded, by id
		final Map<String, CoreComponentConfig> componentConfigById = componentConfigs
				.stream()
				.filter(componentConfig -> !componentConfig.isAmplifier())
				// peek is not used here: Sonar keeps peek for debug.
				.collect(Collectors.toMap(CoreComponentConfig::getId, Function.identity()));

		componentConfigs.stream()// Use the list, not componentConfigById: the map does not keep the order of the configs.
				.filter(componentConfig -> !componentConfig.isAmplifier())
				.forEach(componentConfig -> reactor.addComponent(componentConfig.getId(), componentConfig.getImplClass(), componentConfig.getParams().keySet()));

		// To find the orphan plugins, a container records the ids that the injection resolves.

		final List<String> ids = reactor.proceed();
		// The ids are now in the order of their dependencies.
		// This container records the used ids.
		final ComponentUnusedKeysContainer componentProxyContainer = new ComponentUnusedKeysContainer(componentSpaceWritable);

		for (final String id : ids) {
			final CoreComponentConfig componentConfig = componentConfigById.get(id);
			if (componentConfig != null) {
				// A component of this module, plugins included

				// 2.a Create the component, and wrap it when it has aspects
				final CoreComponent component = createComponentWithOptions(paramManagerOpt, componentProxyContainer, componentConfig);
				// 2.b. Register the component
				componentSpaceWritable.registerComponent(componentConfig.getId(), component);
			}
		}

		//--Find the unused plugins
		final List<String> unusedPluginIds = componentConfigs
				.stream()
				// Only the plugins
				.filter(CoreComponentConfig::isPlugin)
				.map(CoreComponentConfig::getId)
				// Remove the used ids
				.filter(pluginId -> !componentProxyContainer.getUsedKeys().contains(pluginId))
				.toList();

		if (!unusedPluginIds.isEmpty()) {
			throw new VSystemException("plugins '{0}' in module '{1}' are not used by injection", unusedPluginIds, moduleName);
		}
	}

	private void registerAspects(final List<AspectConfig> aspectConfigs) {
		// Create, then register each aspect
		aspectConfigs
				.stream()
				.map(aspectConfig -> createAspect(componentSpaceWritable, aspectConfig))
				.forEach(this::registerAspect);
	}

	private void registerAmplifierMethods(final List<AmplifierMethodConfig> amplifierMethodConfigs) {
		amplifierMethodConfigs
				.stream()
				.map(proxyMethodConfig -> createAmplifierMethod(componentSpaceWritable, proxyMethodConfig))
				.forEach(this::registerProxyMethod);
	}

	private static Aspect createAspect(final Container container, final AspectConfig aspectConfig) {
		// Create the aspect
		final Aspect aspect = DIInjector.newInstance(aspectConfig.aspectClass(), container);
		//---
		Assertion.check()
				.isNotNull(aspect.getAnnotationType());
		return aspect;
	}

	private static AmplifierMethod createAmplifierMethod(final Container container, final AmplifierMethodConfig proxyMethodConfig) {
		// Create the amplifier method
		final AmplifierMethod amplifierMethod = DIInjector.newInstance(proxyMethodConfig.amplifierMethodClass(), container);
		//---
		Assertion.check()
				.isNotNull(amplifierMethod.getAnnotationType());
		return amplifierMethod;
	}

	private void registerAspect(final Aspect aspect) {
		Assertion.check()
				.isNotNull(aspect)
				.isTrue(aspects.stream().noneMatch(a -> a.getClass().equals(aspect.getClass())),
						"aspect {0} already registered with the same class", aspect.getClass())
				.isTrue(aspects.stream().noneMatch(a -> a.getAnnotationType().equals(aspect.getAnnotationType())),
						"aspect {0} already registered with the same annotation", aspect.getClass());
		//-----
		aspects.add(aspect);
	}

	private void registerProxyMethod(final AmplifierMethod proxyMethod) {
		Assertion.check()
				.isNotNull(proxyMethod)
				.isTrue(proxyMethods.stream().noneMatch(a -> a.getClass().equals(proxyMethod.getClass())),
						"proxy {0} already registered with the same class", proxyMethod.getClass())
				.isTrue(proxyMethods.stream().noneMatch(p -> p.getAnnotationType().equals(proxyMethod.getAnnotationType())),
						"proxy {0} already registered with the same annotation", proxyMethod.getClass());
		//-----
		proxyMethods.add(proxyMethod);
	}

	private <C extends CoreComponent> C injectAspects(final C instance, final Class<? extends CoreComponent> implClass) {
		//2. When the component has aspects, the AspectPlugin wraps the instance in a new proxy
		final Map<Method, List<Aspect>> joinPoints = ComponentAspectUtil.createAspectsByMethod(implClass, aspects);
		if (!joinPoints.isEmpty()) {
			return aopPlugin.wrap(instance, joinPoints);
		}
		return instance;
	}

	private static <C extends CoreComponent> C createInstance(
			final Container container,
			final Optional<ParamManager> paramManagerOpt,
			final CoreComponentConfig componentConfig) {
		return (C) createInstance(componentConfig.getImplClass(), container, paramManagerOpt, componentConfig.getParams());
	}

	private CoreComponent createComponentWithOptions(
			final Optional<ParamManager> paramManagerOpt,
			final ComponentUnusedKeysContainer componentContainer,
			final CoreComponentConfig componentConfig) {
		Assertion.check().isFalse(componentConfig.isAmplifier(),
				"a no-amplifier component is expected");
		//---
		// 1. Create the instance
		final CoreComponent instance = createInstance(componentContainer, paramManagerOpt, componentConfig);

		//2. When the component has aspects, the AspectPlugin wraps the instance in a new proxy
		return injectAspects(instance, componentConfig.getImplClass());
	}

	private Amplifier createAmplifier(
			//	final Optional<ParamManager> paramManagerOpt,
			final CoreComponentConfig coreComponentConfig) {
		Assertion.check()
				.isTrue(coreComponentConfig.isAmplifier(), "an amplifier component is expected");
		//---
		//1. Find the aspects of each method
		final Map<Method, List<Aspect>> aspectsByMethod = ComponentAspectUtil.createAspectsByMethod(coreComponentConfig.getApiClass().get(), aspects);

		// 2. Create the proxy, with the aspects and the amplifier methods
		return AmplifierFactory.createAmplifier(
				(Class<? extends Amplifier>) coreComponentConfig.getApiClass().get(),
				proxyMethods,
				aspectsByMethod);
	}

	/**
	 * Creates an instance, then injects the components of the container and the local params.
	 * A local param that the instance does not use makes the call fail.
	 *
	 * @param paramManagerOpt the ParamManager that resolves the global params, when it exists
	 */
	public static <T> T createInstance(
			final Class<T> clazz,
			final Container container,
			final Optional<ParamManager> paramManagerOpt,
			final Map<String, String> params) {
		Assertion.check()
				.isNotNull(paramManagerOpt)
				.isNotNull(params);
		// ---
		final ComponentParamsContainer paramsContainer = new ComponentParamsContainer(paramManagerOpt, params);
		final Container dualContainer = new ComponentDualContainer(container, paramsContainer);
		//---
		final T component = DIInjector.newInstance(clazz, dualContainer);
		Assertion.check()
				.isTrue(paramsContainer.getUnusedKeys().isEmpty(), "some params are not used :'{0}' in component '{1}'", paramsContainer.getUnusedKeys(), clazz);
		return component;
	}

	/**
	 * Injects the fields of an existing instance.
	 * Unlike {@link #createInstance(Class, Container, Optional, Map)}, an unused local param does not make the call fail.
	 */
	public static void injectMembers(
			final Object instance,
			final Container container,
			final Optional<ParamManager> paramManagerOpt,
			final Map<String, String> params) {
		Assertion.check()
				.isNotNull(instance)
				.isNotNull(container)
				.isNotNull(paramManagerOpt)
				.isNotNull(params);
		//-----
		final ComponentParamsContainer paramsContainer = new ComponentParamsContainer(paramManagerOpt, params);
		final Container dualContainer = new ComponentDualContainer(container, paramsContainer);
		DIInjector.injectMembers(instance, dualContainer);
	}

	/**
	 * Closes the registration: a later registration of a component fails.
	 */
	public void endLoading() {
		componentSpaceWritable.closeRegistration();
	}
}
