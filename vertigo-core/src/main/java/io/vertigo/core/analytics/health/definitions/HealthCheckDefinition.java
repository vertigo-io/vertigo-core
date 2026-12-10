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
package io.vertigo.core.analytics.health.definitions;

import java.util.function.Supplier;

import io.vertigo.core.analytics.health.HealthMeasure;
import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.definition.AbstractDefinition;
import io.vertigo.core.node.definition.DefinitionPrefix;

/**
 * A health check in the definition space, with the supplier of its health measure.
 *
 * @author mlaroche, pchretien
 */
@DefinitionPrefix(HealthCheckDefinition.PREFIX)
public final class HealthCheckDefinition extends AbstractDefinition<HealthCheckDefinition> {
	public static final String PREFIX = "Hchk";

	private final String healthCheckName;
	private final String checker;
	private final String module;
	private final String feature;
	private final Supplier<HealthMeasure> checkMethod;

	/**
	 * @param name must start with Hchk
	 * @param checker the id of the component that owns the health check
	 * @param module the name of the module of the checker
	 * @param feature the group of related health checks, for example database or billing
	 */
	public HealthCheckDefinition(
			final String name,
			final String healthCheckName,
			final String checker,
			final String module,
			final String feature,
			final Supplier<HealthMeasure> checkMethod) {
		super(name);
		//
		Assertion.check()
				.isNotBlank(healthCheckName)
				.isNotBlank(checker)
				.isNotBlank(module)
				.isNotBlank(feature)
				.isNotNull(checkMethod);
		//-----
		this.healthCheckName = healthCheckName;
		this.checker = checker;
		this.module = module;
		this.feature = feature;
		this.checkMethod = checkMethod;
	}

	public String getHealthCheckName() {
		return healthCheckName;
	}

	public String getChecker() {
		return checker;
	}

	public String getModule() {
		return module;
	}

	public String getFeature() {
		return feature;
	}

	public Supplier<HealthMeasure> getCheckMethod() {
		return checkMethod;
	}

}
