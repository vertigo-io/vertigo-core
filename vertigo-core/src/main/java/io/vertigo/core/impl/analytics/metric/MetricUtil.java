/*
 * vertigo - application development platform
 *
 * Copyright (C) 2013-2026, Vertigo.io, team@vertigo.io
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
package io.vertigo.core.impl.analytics.metric;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import io.vertigo.core.analytics.metric.Metric;
import io.vertigo.core.analytics.metric.Metrics;
import io.vertigo.core.analytics.metric.definitions.MetricDefinition;
import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.Node;
import io.vertigo.core.node.component.AspectPlugin;
import io.vertigo.core.node.component.CoreComponent;
import io.vertigo.core.util.ClassUtil;
import io.vertigo.core.util.StringUtil;

/**
 * Static methods that create the metric definitions and ask the metric suppliers for their metrics.
 *
 * @author pchretien
 */
public final class MetricUtil {

	private static final String PLUGIN_COUNTER_CHAR = "#";// the counter separator in plugin ids, as in plugin#1 and plugin#2

	private MetricUtil() {
		//private
	}

	/**
	 * Creates a metric definition for each public method of the component marked with {@link Metrics}.
	 * - the method must return a List, and must have no parameter
	 * - the name of the definition is Met, then the component id without #, then $, then the name of the method
	 *
	 * @param aopPlugin unwraps the component, so that the scan reads its real class
	 */
	public static List<MetricDefinition> createMetricDefinitions(final String componentId, final CoreComponent component, final AspectPlugin aopPlugin) {
		Assertion.check()
				.isNotBlank(componentId)
				.isNotNull(component)
				.isNotNull(aopPlugin);

		//-- map each component id to the name of its module
		final Map<String, String> featureByComponentId = new HashMap<>();
		Node.getNode().getNodeConfig().moduleConfigs()
				.forEach(moduleConfig -> moduleConfig.getComponentConfigs()
						.forEach(componentConfig -> featureByComponentId.put(componentConfig.getId(), moduleConfig.name())));
		//-----
		//1. find the marked methods
		return Stream.of(aopPlugin.unwrap(component).getClass().getMethods())
				.filter(method -> method.isAnnotationPresent(Metrics.class))
				.map(method -> {
					Assertion.check()
							.isTrue(List.class.isAssignableFrom(method.getReturnType()), "metrics supplier methods of class {0} must return a List of Metric instead of {1}", component.getClass(), method.getReturnType())
							.isTrue(method.getParameterTypes().length == 0, "metrics supplier methods of class {0} must not have any parameter", component.getClass());
					//-----
					//2. create a definition for each method
					// remove # because a definition name cannot contain it
					final String metricDefinitionName = MetricDefinition.PREFIX + StringUtil.first2UpperCase(componentId.replace(PLUGIN_COUNTER_CHAR, "")) + "$" + method.getName();
					return new MetricDefinition(
							metricDefinitionName,
							() -> (List<Metric>) ClassUtil.invoke(component, method));
				})
				.toList();

	}

	/**
	 * Asks the supplier of each metric definition for its metrics now, and returns them in one list.
	 */
	public static List<Metric> getMetrics() {
		return Node.getNode().getDefinitionSpace().getAll(MetricDefinition.class).stream()
				.flatMap(metricDefinition -> metricDefinition.getMetricSupplier().get().stream())
				.toList();
	}

}
