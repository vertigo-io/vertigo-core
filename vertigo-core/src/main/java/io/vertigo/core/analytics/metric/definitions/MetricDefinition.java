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
package io.vertigo.core.analytics.metric.definitions;

import java.util.List;
import java.util.function.Supplier;

import io.vertigo.core.analytics.metric.Metric;
import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.definition.AbstractDefinition;
import io.vertigo.core.node.definition.DefinitionPrefix;

/**
 * A metric supplier in the definition space.
 *
 * @author mlaroche, pchretien
 */
@DefinitionPrefix(MetricDefinition.PREFIX)
public final class MetricDefinition extends AbstractDefinition<MetricDefinition> {
	public static final String PREFIX = "Met";
	private final Supplier<List<Metric>> metricSupplier;

	/**
	 * @param name must start with Met
	 */
	public MetricDefinition(
			final String name,
			final Supplier<List<Metric>> metricSupplier) {
		super(name);
		//---
		Assertion.check().isNotNull(metricSupplier);
		//---
		this.metricSupplier = metricSupplier;
	}

	public Supplier<List<Metric>> getMetricSupplier() {
		return metricSupplier;
	}

}
