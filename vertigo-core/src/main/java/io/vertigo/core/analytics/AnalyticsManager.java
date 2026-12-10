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
package io.vertigo.core.analytics;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

import io.vertigo.core.analytics.health.HealthCheck;
import io.vertigo.core.analytics.health.HealthStatus;
import io.vertigo.core.analytics.metric.Metric;
import io.vertigo.core.analytics.trace.TraceSpan;
import io.vertigo.core.analytics.trace.Tracer;
import io.vertigo.core.node.component.Manager;

/**
 * Gives access to the traces, the health checks and the metrics of the node.
 * - a trace inside another trace of the same thread makes a child span
 * - each root span goes to the connectors when it ends
 *
 * @author pchretien, npiedeloup
 */
public interface AnalyticsManager extends Manager {

	/**
	 * Runs the consumer in a new span.
	 * If the consumer throws an exception, the method marks the span as failed and throws the exception again.
	 *
	 * @param category must match [a-z][a-z0-9]*
	 */
	void trace(final String category, final String name, Consumer<Tracer> consumer);

	/**
	 * Same as {@link #trace}, but returns the result of the function.
	 *
	 * @param category must match [a-z][a-z0-9]*
	 */
	<O> O traceWithReturn(final String category, final String name, Function<Tracer, O> function);

	/**
	 * @return the tracer of the last open trace on the current thread, or empty outside a trace
	 */
	Optional<Tracer> getCurrentTracer();

	/**
	 * Gives a span built with {@link TraceSpan#builder} to the connectors.
	 * Use it for a process that runs on more than one thread.
	 * For other processes, use {@link #trace} or {@link #traceWithReturn}.
	 */
	void addSpan(TraceSpan span);

	/**
	 * Runs all the health checks now.
	 * A health check that throws an exception gives a RED health measure with the message of the exception.
	 */
	List<HealthCheck> getHealthChecks();

	/**
	 * @return RED if a health check is RED, else YELLOW if a health check is YELLOW, else GREEN
	 */
	HealthStatus aggregate(List<HealthCheck> healthChecks);

	/**
	 * Asks all the metric suppliers for their metrics now.
	 */
	List<Metric> getMetrics();
}
