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
package io.vertigo.core.impl.analytics;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

import jakarta.inject.Inject;

import io.vertigo.core.analytics.AnalyticsManager;
import io.vertigo.core.analytics.health.HealthCheck;
import io.vertigo.core.analytics.health.HealthStatus;
import io.vertigo.core.analytics.metric.Metric;
import io.vertigo.core.analytics.trace.TraceSpan;
import io.vertigo.core.analytics.trace.Tracer;
import io.vertigo.core.daemon.DaemonScheduled;
import io.vertigo.core.impl.analytics.health.HealthUtil;
import io.vertigo.core.impl.analytics.metric.MetricUtil;
import io.vertigo.core.impl.analytics.trace.TracerProviderUtil;
import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.Node;
import io.vertigo.core.node.component.AspectPlugin;
import io.vertigo.core.node.component.CoreComponent;
import io.vertigo.core.node.definition.Definition;
import io.vertigo.core.node.definition.DefinitionSpace;
import io.vertigo.core.node.definition.SimpleDefinitionProvider;

/**
 * Default {@link AnalyticsManager}.
 * - when the node starts, it registers a definition for each health check and each metric supplier of the components
 * - it gives each span to all the connectors
 * - every hour, two daemons give all the health checks and all the metrics to the connectors
 * - without a connector, the two daemons do nothing
 *
 * @author pchretien
 */
public final class AnalyticsManagerImpl implements AnalyticsManager, SimpleDefinitionProvider {

	private final List<AnalyticsConnectorPlugin> processConnectorPlugins;

	private final boolean enabled;

	@Inject
	public AnalyticsManagerImpl(
			final List<AnalyticsConnectorPlugin> processConnectorPlugins) {
		Assertion.check().isNotNull(processConnectorPlugins);
		//---
		this.processConnectorPlugins = processConnectorPlugins;
		// without a connector, the daemons do nothing
		enabled = !this.processConnectorPlugins.isEmpty();
	}

	@Override
	public List<? extends Definition> provideDefinitions(final DefinitionSpace definitionSpace) {
		Assertion.check().isNotNull(definitionSpace);
		//---
		// unwrap each component: the scan must read its real class, not the proxy of the aspects
		final AspectPlugin aspectPlugin = Node.getNode().getNodeConfig().bootConfig().aspectPlugin();
		return Node.getNode().getComponentSpace().keySet()
				.stream()
				.flatMap(id -> Stream.concat(
						//health
						HealthUtil.createHealthCheckDefinitions(id, Node.getNode().getComponentSpace().resolve(id, CoreComponent.class), aspectPlugin).stream(),
						//metrics
						MetricUtil.createMetricDefinitions(id, Node.getNode().getComponentSpace().resolve(id, CoreComponent.class), aspectPlugin).stream()))
				.toList();
	}

	/*----------------- Trace ------------------*/

	@Override
	public void trace(final String category, final String name, final Consumer<Tracer> consumer) {
		Assertion.check()
				.isNotBlank(category)
				.isNotBlank(name)
				.isNotNull(consumer);
		//---
		TracerProviderUtil.trace(category, name, consumer, this::onClose);
	}

	@Override
	public <O> O traceWithReturn(final String category, final String name, final Function<Tracer, O> function) {
		Assertion.check()
				.isNotBlank(category)
				.isNotBlank(name)
				.isNotNull(function);
		//---
		return TracerProviderUtil.traceWithReturn(category, name, function, this::onClose);
	}

	@Override
	public void addSpan(final TraceSpan process) {
		Assertion.check().isNotNull(process);
		//---
		onClose(process);
	}

	@Override
	public Optional<Tracer> getCurrentTracer() {
		return TracerProviderUtil.getCurrentTracer();
	}

	private void onClose(final TraceSpan span) {
		Assertion.check().isNotNull(span);
		//---
		processConnectorPlugins.forEach(
				processConnectorPlugin -> processConnectorPlugin.add(span));
	}

	/*----------------- Health ------------------*/

	/**
	 * Runs all the health checks and gives the results to each connector.
	 */
	@DaemonScheduled(name = "DmnAnalyticsHealth", periodInSeconds = 60 * 60) //every hour
	public void sendHealthChecks() {
		if (enabled) {
			final List<HealthCheck> healthChecks = getHealthChecks();
			processConnectorPlugins.forEach(
					connectorPlugin -> healthChecks.forEach(connectorPlugin::add));
		}
	}

	@Override
	public List<HealthCheck> getHealthChecks() {
		return HealthUtil.getHealthChecks();
	}

	@Override
	public HealthStatus aggregate(final List<HealthCheck> healthChecks) {
		Assertion.check().isNotNull(healthChecks);
		//---
		return HealthUtil.aggregate(healthChecks);
	}

	/*----------------- Metrics ------------------*/

	/**
	 * Asks all the metric suppliers for their metrics and gives the metrics to each connector.
	 */
	@DaemonScheduled(name = "DmnAnalyticsMetric", periodInSeconds = 60 * 60) //every hour
	public void sendMetrics() {
		if (enabled) {
			final List<Metric> metrics = getMetrics();
			processConnectorPlugins.forEach(
					connectorPlugin -> metrics.forEach(connectorPlugin::add));
		}
	}

	@Override
	public List<Metric> getMetrics() {
		return MetricUtil.getMetrics();
	}

}
