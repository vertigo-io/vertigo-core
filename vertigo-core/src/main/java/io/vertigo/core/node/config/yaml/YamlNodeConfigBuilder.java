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
package io.vertigo.core.node.config.yaml;

import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.Builder;
import io.vertigo.core.lang.ClassSelector;
import io.vertigo.core.lang.ClassSelector.MethodConditions;
import io.vertigo.core.lang.Tuple;
import io.vertigo.core.node.component.ComponentInitializer;
import io.vertigo.core.node.component.Plugin;
import io.vertigo.core.node.config.BootConfig;
import io.vertigo.core.node.config.BootConfigBuilder;
import io.vertigo.core.node.config.Feature;
import io.vertigo.core.node.config.Features;
import io.vertigo.core.node.config.LogConfig;
import io.vertigo.core.node.config.NodeConfig;
import io.vertigo.core.node.config.NodeConfigBuilder;
import io.vertigo.core.node.config.yaml.YamlAppConfig.YamlModuleConfig;
import io.vertigo.core.param.Param;
import io.vertigo.core.util.ClassUtil;
import io.vertigo.core.util.FileUtil;

/**
 * Builds a {@link NodeConfig} from YAML files and params.
 * - a value ${boot.xxx} takes the value of the param boot.xxx, only in the node section and in the boot plugins
 * - an item without a __flags__ list is always enabled
 * - an item with a __flags__ list is enabled when at least one condition of the list is true
 * - a condition joins flags with "and", "AND" or "&&"
 * - "!flag" is true when the flag is not active
 *
 * @author mlaroche
 */
public final class YamlNodeConfigBuilder implements Builder<NodeConfig> {

	private static final String FLAGS = "__flags__";

	private static final Object[] EMPTY_ARRAY = {};

	private final NodeConfigBuilder nodeConfigBuilder = NodeConfig.builder();
	private final BootConfigBuilder bootConfigBuilder = BootConfig.builder();
	private final Set<String> activeFlags;
	private final YamlConfigParams params;

	/**
	 * The param boot.activeFlags gives the active flags, separated by ";".
	 * This constructor removes this param from the given Properties.
	 */
	public YamlNodeConfigBuilder(final Properties params) {
		Assertion.check().isNotNull(params);
		//---
		if (params.containsKey("boot.activeFlags")) {
			activeFlags = new HashSet<>(Arrays.asList(params.getProperty("boot.activeFlags").split(";")));
			params.remove("boot.activeFlags");
		} else {
			activeFlags = Collections.emptySet();
		}
		this.params = new YamlConfigParams(params);
	}

	/**
	 * Reads each file as a URL, else as a resource of the context class loader.
	 * Two files cannot set the same key of the node section.
	 */
	public YamlNodeConfigBuilder withFiles(final String... yamlFileNames) {
		Assertion.check()
				.isNotNull(yamlFileNames);
		//---
		Stream.of(yamlFileNames)
				.map(xmlModulesFileName -> createURL(xmlModulesFileName, Optional.empty()))
				.forEach(this::handleYamlFileConfig);
		return this;
	}

	/**
	 * Reads each file as a URL, else as a resource relative to relativeRootClass.
	 * Two files cannot set the same key of the node section.
	 */
	public YamlNodeConfigBuilder withFiles(final Class<?> relativeRootClass, final String... yamlFileNames) {
		Assertion.check()
				.isNotNull(relativeRootClass)
				.isNotNull(yamlFileNames);
		//---
		Stream.of(yamlFileNames)
				.map(xmlModulesFileName -> createURL(xmlModulesFileName, Optional.of(relativeRootClass)))
				.forEach(this::handleYamlFileConfig);
		return this;
	}

	private void handleYamlFileConfig(final URL yamlConfigURL) {

		final Yaml yaml = new Yaml(new Constructor(YamlAppConfig.class, new LoaderOptions()));
		final YamlAppConfig yamlNodeConfig = yaml.loadAs(FileUtil.read(yamlConfigURL), YamlAppConfig.class);
		//--- node
		handleNodeConfig(yamlNodeConfig);
		//--- boot
		handleBoot(yamlNodeConfig);
		//--- modules
		yamlNodeConfig.modules
				.entrySet()
				.stream()
				.forEach(entry -> handleYamlModuleConfig(entry.getKey(), entry.getValue()));
		//--- initializers
		yamlNodeConfig.initializers
				.forEach(initializerConfig -> {
					Assertion.check()
							.isTrue(initializerConfig.size() == 1, "an initializer is defined by it's class");
					// ---
					final Map.Entry<String, Map<String, Object>> initializerEntry = initializerConfig.entrySet().iterator().next();
					if (isEnabledByFlag(getFlagsOfMapParams(initializerEntry.getValue()))) {
						nodeConfigBuilder.addInitializer(ClassUtil.classForName(initializerEntry.getKey(), ComponentInitializer.class));
					}
				});
	}

	private void handleNodeConfig(final YamlAppConfig yamlAppConfig) {
		if (yamlAppConfig.node != null) {
			final String appName = yamlAppConfig.node.appName;
			final String nodeId = yamlAppConfig.node.nodeId;
			final String endPoint = yamlAppConfig.node.endPoint;
			if (appName != null) {
				nodeConfigBuilder.withAppName(evalParamValue(appName));
			}
			if (nodeId != null) {
				nodeConfigBuilder.withNodeId(evalParamValue(nodeId));
			}
			if (endPoint != null) {
				nodeConfigBuilder.withEndPoint(evalParamValue(endPoint));
			}
		}
	}

	private void handleBoot(final YamlAppConfig yamlAppConfig) {
		if (yamlAppConfig.boot != null) {
			if (yamlAppConfig.boot.params != null) {
				final String locales = yamlAppConfig.boot.params.get("locales");
				final String defaultZoneId = yamlAppConfig.boot.params.get("defaultZoneId");
				if (locales != null) {
					if (defaultZoneId == null) {
						bootConfigBuilder
								.withLocales(locales);
					} else {
						bootConfigBuilder
								.withLocalesAndDefaultZoneId(locales, defaultZoneId);
					}
				}
			}
			yamlAppConfig.boot.plugins.forEach(
					plugin -> {
						Assertion.check()
								.isTrue(plugin.size() == 1, "a plugin is defined by it's class");
						// ---
						final Map.Entry<String, Map<String, Object>> pluginEntry = plugin.entrySet().iterator().next();
						if (isEnabledByFlag(getFlagsOfMapParams(pluginEntry.getValue()))) {
							bootConfigBuilder
									.addPlugin(
											ClassUtil.classForName(pluginEntry.getKey(), Plugin.class),
											getParams(pluginEntry.getValue(), this::evalParamValue));
						}
					});
		}
	}

	private void handleYamlModuleConfig(final String featuresClassName, final YamlModuleConfig yamlModuleConfig) {
		if (yamlModuleConfig == null) {
			// the module has no body, so it has no flag and no feature
			// the node adds the module with only what buildFeatures adds
			nodeConfigBuilder.addModule(ClassUtil.newInstance(featuresClassName, Features.class).build());
		} else {
			// the module has a body: flags, features and plugins
			if (isEnabledByFlag(yamlModuleConfig.__flags__)) {
				final Features<?> moduleConfigByFeatures = ClassUtil.newInstance(featuresClassName, Features.class);
				final Map<String, Method> featureMethods = ClassSelector
						.from(moduleConfigByFeatures.getClass())
						.filterMethods(MethodConditions.annotatedWith(Feature.class))
						.findMethods()
						.stream()
						.map(Tuple::val2)
						.collect(Collectors.toMap(method -> method.getAnnotation(Feature.class).value(), Function.identity()));

				if (yamlModuleConfig.features != null) {
					yamlModuleConfig.features
							.forEach(feature -> {
								Assertion.check()
										.isFalse(feature.containsKey(FLAGS), "can't read flags as intended in feature {0} (module's flags: {1})", featuresClassName, yamlModuleConfig.__flags__)
										.isTrue(feature.size() > 0, "missing feature")
										.isTrue(feature.size() == 1, "a feature '{0}' should be designed by it's class only (may add indents)", feature.keySet().iterator().next());
								final Map.Entry<String, Map<String, Object>> featureEntry = feature.entrySet().iterator().next();
								final String featureClassName = featureEntry.getKey();
								final Method methodForFeature = featureMethods.get(featureClassName);
								Assertion.check()
										.isNotNull(methodForFeature, "Unable to find method for feature '{0}' in feature class '{1}'", featureClassName, featuresClassName);
								final Map<String, Object> paramsMap = featureEntry.getValue();
								if (isEnabledByFlag(getFlagsOfMapParams(paramsMap))) {
									ClassUtil.invoke(moduleConfigByFeatures, methodForFeature, findMethodParameters(paramsMap, methodForFeature));
								}
							});
				}

				if (yamlModuleConfig.featuresConfig != null) {
					yamlModuleConfig.featuresConfig
							.forEach(featureConfig -> {
								Assertion.check()
										.isFalse(featureConfig.containsKey(FLAGS), "can't read flags as intended in featureConfig {0} (module's flags: {1})", featuresClassName,
												yamlModuleConfig.__flags__)
										.isTrue(featureConfig.size() > 0, "missing featureConfig")
										.isTrue(featureConfig.size() == 1, "a featureConfig '{0}' should be designed by it's name only (may add indents)", featureConfig.keySet().iterator().next());
								final Map.Entry<String, Map<String, Object>> featureEntry = featureConfig.entrySet().iterator().next();
								final String featureClassName = featureEntry.getKey();
								final Method methodForFeature = featureMethods.get(featureClassName);
								Assertion.check()
										.isNotNull(methodForFeature, "Unable to find method for feature '{0}' in feature class '{1}'", featureClassName, featuresClassName);
								final Map<String, Object> paramsMap = featureEntry.getValue();
								if (isEnabledByFlag(getFlagsOfMapParams(paramsMap))) {
									ClassUtil.invoke(moduleConfigByFeatures, methodForFeature, findMethodParameters(paramsMap, methodForFeature));
								}
							});
				}

				yamlModuleConfig.plugins.forEach(
						plugin -> {
							Assertion.check()
									.isTrue(plugin.size() == 1, "a plugin is defined by it's class");
							// ---
							final Map.Entry<String, Map<String, Object>> pluginEntry = plugin.entrySet().iterator().next();
							final String pluginClassName = pluginEntry.getKey();
							final Map<String, Object> paramsMap = pluginEntry.getValue();
							if (isEnabledByFlag(getFlagsOfMapParams(paramsMap))) {
								moduleConfigByFeatures
										.addPlugin(
												ClassUtil.classForName(pluginClassName, Plugin.class),
												getParams(plugin.get(pluginClassName)));
							}
						});
				nodeConfigBuilder.addModule(moduleConfigByFeatures.build());
			}
		}
	}

	private static List<String> getFlagsOfMapParams(final Map<String, Object> paramsMap) {
		if (paramsMap == null || !paramsMap.containsKey(FLAGS)) {
			return Collections.emptyList();
		}
		// the flags must be a list
		Assertion.check()
				.isTrue(List.class.isAssignableFrom(paramsMap.get(FLAGS).getClass()), "flags are array of strings");
		return (List<String>) paramsMap.get(FLAGS);
	}

	private boolean isEnabledByFlag(final List<String> flags) {
		Assertion.check()
				.isNotNull(flags);
		//---
		if (flags.isEmpty()) {
			return true;// an item without flags is always enabled
		}
		return flags.stream()
				.anyMatch(flag -> {
					Assertion.check().isNotBlank(flag, "A flag cannot be empty");

					return Pattern.compile("\s+((and)|(&&))\s+", Pattern.CASE_INSENSITIVE).splitAsStream(flag) //CASE_INSENSITIVE accepts "and" and "AND"
							.allMatch(andflag -> {
								Assertion.check()
										.isNotBlank(andflag, "Missing member of 'AND' flag clause")
										.isFalse(andflag.indexOf(' ') >= 0, "flags can't contains spaces ({0})", flag);
								if (andflag.charAt(0) == '!') {
									return !activeFlags.contains(andflag.substring(1));
								}
								return activeFlags.contains(andflag);
							});
				});
	}

	private static Object[] findMethodParameters(final Map<String, Object> paramsConfig, final Method method) {
		Assertion.check()
				.isTrue(method.getParameterCount() <= 1, "A feature method can have 0 parameter or a single Param... parameter");
		if (method.getParameterCount() == 1) {
			return new Object[] { getParams(paramsConfig) };
		}
		return EMPTY_ARRAY;

	}

	private static Param[] getParams(final Map<String, Object> paramsConfig) {
		return getParams(paramsConfig, UnaryOperator.identity());
	}

	private static Param[] getParams(final Map<String, Object> paramsConfig, final UnaryOperator<String> paramValueEvaluator) {
		if (paramsConfig == null) {
			return new Param[0];
		}
		return paramsConfig.entrySet()
				.stream()
				.filter(paramEntry -> !FLAGS.equals(paramEntry.getKey()))
				.map(paramEntry -> Param.of(paramEntry.getKey(), paramValueEvaluator.apply(String.valueOf(paramEntry.getValue()))))
				.toArray(Param[]::new);
	}

	public YamlNodeConfigBuilder withLogConfig(final LogConfig logConfig) {
		Assertion.check().isNotNull(logConfig);
		//-----
		bootConfigBuilder.withLogConfig(logConfig);
		return this;
	}

	@Override
	public NodeConfig build() {
		return nodeConfigBuilder
				.withBoot(bootConfigBuilder.build())
				.withActiveFlags(activeFlags)
				.build();
	}

	private static URL createURL(final String fileName, final Optional<Class<?>> relativeRootClassOpt) {
		Assertion.check().isNotBlank(fileName);
		//-----
		try {
			return new URL(fileName);
		} catch (final MalformedURLException e) {
			//fileName is not a URL: find it in the classpath
			final URL url = relativeRootClassOpt
					.map(relativeRootClass -> relativeRootClass.getResource(fileName))
					.orElseGet(() -> Thread.currentThread().getContextClassLoader().getResource(fileName));
			Assertion.check().isNotNull(url, "Unable to retrieve the file [" + fileName + "]");
			return url;
		}
	}

	private String evalParamValue(final String paramValue) {
		if (paramValue.startsWith("${boot.") && paramValue.endsWith("}")) {
			final String property = paramValue.substring("${".length(), paramValue.length() - "}".length());
			return params.getParam(property);
		}
		return paramValue;
	}

}
