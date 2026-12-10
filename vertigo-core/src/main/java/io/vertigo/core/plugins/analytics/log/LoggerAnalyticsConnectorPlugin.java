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

import java.util.Collections;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.google.gson.Gson;

import io.vertigo.core.analytics.health.HealthCheck;
import io.vertigo.core.analytics.metric.Metric;
import io.vertigo.core.analytics.trace.TraceSpan;
import io.vertigo.core.impl.analytics.AnalyticsConnectorPlugin;
import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.json.CoreJsonAdapters;

/**
 * Sends the spans, the metrics and the health checks to log4j, as JSON, at INFO level.
 * - a span goes to the logger of its category
 * - a metric goes to the logger metric
 * - a health check goes to the logger health
 * - each JSON text is an array with one element
 *
 * @author mlaroche,pchretien,npiedeloup
 */
public final class LoggerAnalyticsConnectorPlugin implements AnalyticsConnectorPlugin {

	private static final Logger LOGGER_HEALTH = LogManager.getLogger("health");
	private static final Logger LOGGER_METRIC = LogManager.getLogger("metric");

	private static final Gson GSON = CoreJsonAdapters.V_CORE_GSON;

	@Override
	public void add(final TraceSpan span) {
		Assertion.check().isNotNull(span);
		//---
		final Logger logger = LogManager.getLogger(span.getCategory());
		if (logger.isInfoEnabled()) {
			final String json = GSON.toJson(Collections.singletonList(span));
			logger.info(json);
		}
	}

	@Override
	public void add(final Metric metric) {
		Assertion.check().isNotNull(metric);
		//---
		if (LOGGER_METRIC.isInfoEnabled()) {
			final String json = GSON.toJson(Collections.singletonList(metric));
			LOGGER_METRIC.info(json);
		}

	}

	@Override
	public void add(final HealthCheck healthCheck) {
		Assertion.check().isNotNull(healthCheck);
		//---
		if (LOGGER_HEALTH.isInfoEnabled()) {
			final String json = GSON.toJson(Collections.singletonList(healthCheck));
			LOGGER_HEALTH.info(json);
		}

	}

}
