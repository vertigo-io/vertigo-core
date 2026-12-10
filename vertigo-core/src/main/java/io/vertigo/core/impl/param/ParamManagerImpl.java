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
package io.vertigo.core.impl.param;

import java.util.List;
import java.util.Optional;

import jakarta.inject.Inject;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.param.Param;
import io.vertigo.core.param.ParamManager;

/**
 * Default {@link ParamManager}.
 * - the manager asks its plugins in order and keeps the first value
 * - getParam throws an IllegalArgumentException when no plugin has the param
 *
 * @author pchretien, npiedeloup
 */
public final class ParamManagerImpl implements ParamManager {
	private final List<ParamPlugin> paramPlugins;

	@Inject
	public ParamManagerImpl(final List<ParamPlugin> paramPlugins) {
		Assertion.check().isNotNull(paramPlugins);
		//-----
		this.paramPlugins = paramPlugins;
	}

	@Override
	public Param getParam(final String paramName) {
		return getOptionalParam(paramName)
				.orElseThrow(() -> new IllegalArgumentException("param '" + paramName + "' not found"));
	}

	@Override
	public Optional<Param> getOptionalParam(final String paramName) {
		Assertion.check().isNotBlank(paramName);
		//-----
		return paramPlugins
				.stream()
				.map(paramPlugin -> paramPlugin.getParam(paramName))
				.filter(Optional::isPresent)
				.map(Optional::get)
				.findFirst();
	}
}
