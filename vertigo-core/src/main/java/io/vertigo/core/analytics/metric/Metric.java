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
package io.vertigo.core.analytics.metric;

import java.time.Instant;
import io.vertigo.core.lang.Assertion;

/**
 * The value of a metric at a given instant, with the status of the measured operation.
 *
 * @param module can be null
 * @param value can be null
 *
 * @author mlaroche, pchretien
 */
public record Metric(
		Instant measureInstant,
		String name,
		String module, // may be null
		String feature,
		Double value, // may be null
		Status status) {

	public enum Status {
		/**
		 * The measured operation succeeded, for example a mail was sent.
		 */
		SUCCESS,
		/**
		 * The measured operation failed, for example a mail was not sent.
		 */
		ERROR
	}

	public Metric {
		Assertion.check()
				.isNotNull(measureInstant)
				.isNotBlank(name)
				.isNotBlank(feature)
				.isNotNull(status);
	}

	public static MetricBuilder builder() {
		return new MetricBuilder();
	}
}
