/**
 * vertigo - application development platform
 *
 * Copyright (C) 2013-2023, Vertigo.io, team@vertigo.io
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
package io.vertigo.core.node.component.loader;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.component.Container;
import io.vertigo.core.param.ParamEnvUtil;
import io.vertigo.core.param.Param;
import io.vertigo.core.param.ParamManager;

/**
 * A {@link Container} of the local params of a component, given as strings.
 * - resolve converts the value to the requested type
 * - getUnusedKeys gives the params that no injection resolved
 *
 * @author pchretien
 */
final class ComponentParamsContainer implements Container {
	private final Optional<ParamManager> paramManagerOpt;
	private final Map<String, String> params;
	private final Set<String> unusedKeys;

	ComponentParamsContainer(final Optional<ParamManager> paramManagerOpt, final Map<String, String> params) {
		Assertion.check()
				.isNotNull(paramManagerOpt)
				.isNotNull(params);
		//-----
		this.paramManagerOpt = paramManagerOpt;
		this.params = params;
		unusedKeys = new HashSet<>(params.keySet());
	}

	@Override
	public boolean contains(final String id) {
		Assertion.check()
				.isNotBlank(id);
		//-----
		return params.containsKey(id);
	}

	@Override
	public <O> O resolve(final String id, final Class<O> clazz) {
		Assertion.check()
				.isNotBlank(id)
				.isNotNull(clazz)
				.isTrue(params.containsKey(id), "param '{0}' of type '{1}' has not be registered.", id, clazz.getSimpleName());
		//-----
		unusedKeys.remove(id);
		// null when the value refers to a global param that does not exist, with no default value
		return getParam(id).map(p -> p.getValue(clazz)).orElse(null);
	}

	@Override
	public Set<String> keySet() {
		return Collections.unmodifiableSet(params.keySet());
	}

	private Optional<Param> getParam(final String paramName) {
		Assertion.check()
				.isNotNull(paramName);
		//-----
		final String paramValue = params.get(paramName);
		return ParamEnvUtil.getParam(paramName, paramValue, paramManagerOpt);
	}

	Set<String> getUnusedKeys() {
		return unusedKeys;
	}
}
