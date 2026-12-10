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
package io.vertigo.core.analytics.health;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.Builder;

/**
 * Builds a health measure with exactly one status.
 * - a second call to a status method fails
 * - each message can be null
 *
 * @author pchretien
 */
public final class HealthMeasureBuilder implements Builder<HealthMeasure> {
	private HealthStatus myHealthStatus;
	private String myMessage; //may be null

	HealthMeasureBuilder() {
		//package-private: use HealthMeasure.builder()
	}

	public HealthMeasureBuilder withGreenStatus() {
		return withGreenStatus(null);
	}

	public HealthMeasureBuilder withGreenStatus(final String message) {
		return withStatus(HealthStatus.GREEN, message);
	}

	public HealthMeasureBuilder withYellowStatus(final String message) {
		return withStatus(HealthStatus.YELLOW, message);
	}

	public HealthMeasureBuilder withRedStatus(final String message) {
		return withStatus(HealthStatus.RED, message);
	}

	private HealthMeasureBuilder withStatus(final HealthStatus healthStatus, final String message) {
		Assertion.check()
				.isNull(myHealthStatus, "status already set")
				.isNotNull(healthStatus);
		//---
		myHealthStatus = healthStatus;
		myMessage = message;
		return this;
	}

	@Override
	public HealthMeasure build() {
		return new HealthMeasure(myHealthStatus, myMessage);
	}
}
