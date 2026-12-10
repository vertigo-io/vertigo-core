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
package io.vertigo.core.plugins.analytics.log;

import java.util.Optional;

import jakarta.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;

import com.google.gson.JsonObject;

import io.vertigo.core.analytics.health.HealthCheck;
import io.vertigo.core.analytics.metric.Metric;
import io.vertigo.core.analytics.trace.TraceSpan;
import io.vertigo.core.impl.analytics.AnalyticsConnectorPlugin;
import io.vertigo.core.lang.Assertion;
import io.vertigo.core.param.ParamValue;

/**
 * Sends a short JSON summary of each span to the logger of its category.
 * - the summary has the name and the duration of the span
 * - with the param aggregatedBy, the summary also has the count and the total duration of the child spans of this category
 * - the count looks at all depths
 * - a count of zero does not appear in the summary
 * - a span longer than durationThreshold goes to the ERROR level
 * - the other spans go to the INFO level
 * - the ThreadContext has source=smartLogger while the plugin logs
 * - the plugin ignores the metrics and the health checks
 *
 * @author mlaroche,pchretien
 */
public final class SmartLoggerAnalyticsConnectorPlugin implements AnalyticsConnectorPlugin {

	private final Optional<String> aggregatedByOpt;
	private final Long durationThreshold;

	/**
	 * @param aggregatedByOpt the category of the child spans to count, empty for no count
	 * @param durationThresholdOpt in milliseconds, 1000 by default
	 */
	@Inject
	public SmartLoggerAnalyticsConnectorPlugin(
			@ParamValue("aggregatedBy") final Optional<String> aggregatedByOpt,
			@ParamValue("durationThreshold") final Optional<Long> durationThresholdOpt) {
		Assertion.check()
				.isNotNull(aggregatedByOpt)
				.isNotNull(durationThresholdOpt);
		//---
		this.aggregatedByOpt = aggregatedByOpt;
		// see Jakob Nielsen: https://www.nngroup.com/articles/response-times-3-important-limits/
		durationThreshold = durationThresholdOpt.orElse(1000L);
	}

	@Override
	public void add(final TraceSpan span) {
		Assertion.check().isNotNull(span);
		//---
		final JsonObject jsonObject = new JsonObject();
		jsonObject.addProperty("name", span.getName());
		jsonObject.addProperty("durationMillis", span.getDurationMillis());

		if (aggregatedByOpt.isPresent()) {
			final AggregatedResult result = new AggregatedResult();
			buildCountAndFullDurationByCategory(span, aggregatedByOpt.get(), result);
			if (result.count != 0) {
				final JsonObject aggregatedObject = new JsonObject();
				aggregatedObject.addProperty("count", result.count);
				aggregatedObject.addProperty("durationMillis", result.duration);
				//--
				jsonObject.add(aggregatedByOpt.get(), aggregatedObject);
			}
		}

		final Logger logger = LogManager.getLogger(span.getCategory());
		ThreadContext.put("source", "smartLogger"); // lets a log config filter these logs
		try {
			if (span.getDurationMillis() > durationThreshold) {
				logger.error(jsonObject.toString());
			} else if (logger.isInfoEnabled()) {
				logger.info(jsonObject.toString());
			}
		} finally {
			ThreadContext.remove("source");
		}
	}

	// the search does not look inside a span of the category
	private static void buildCountAndFullDurationByCategory(final TraceSpan span, final String category, final AggregatedResult aggregatedResult) {
		span.getChildSpans()
				.stream()
				.filter(subprocess -> category.equals(subprocess.getCategory()))
				.forEach(subprocess -> {
					aggregatedResult.count++;
					aggregatedResult.duration += subprocess.getDurationMillis();
				});

		//---
		span.getChildSpans()
				.stream()
				.filter(subprocess -> !category.equals(subprocess.getCategory()))
				.forEach(subprocess -> buildCountAndFullDurationByCategory(subprocess, category, aggregatedResult));

	}

	static class AggregatedResult {
		int count;
		long duration;
	}

	@Override
	public void add(final Metric metric) {
		Assertion.check().isNotNull(metric);
		//nothing

	}

	@Override
	public void add(final HealthCheck healthCheck) {
		Assertion.check().isNotNull(healthCheck);
		//nothing

	}
}
