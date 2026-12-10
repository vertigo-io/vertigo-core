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
package io.vertigo.core.param;

import java.util.Optional;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.Node;

/**
 * Resolves the param values of the form "${name}" or "${name!default}", also before the ParamManager exists.
 *
 * @author npiedeloup
 */
public final class ParamEnvUtil {

	private ParamEnvUtil() {
		//Empty for utility class
	}

	/**
	 * Resolves a value "${name}" or "${name!default}", and keeps any other value as it is.
	 * - with a ParamManager, the ParamManager gives the value of name
	 * - without a ParamManager, the system properties, then the environment variables give it
	 * - when no source gives a value, the default applies
	 *
	 * @param paramManagerOpt when empty, the ParamManager of the node is used, if the node has one
	 * @return empty when no source gives a value and there is no default
	 */
	public static Optional<Param> getParam(final String paramName, final String paramValue, final Optional<ParamManager> paramManagerOpt) {
		Assertion.check()
				.isNotBlank(paramName)
				.isNotNull(paramValue)
				.isNotNull(paramManagerOpt);
		// -----
		if (paramValue.startsWith("${") && paramValue.endsWith("}")) {
			final int defaultValueIdx = paramValue.indexOf('!');
			final String property = paramValue.substring("${".length(), defaultValueIdx > 0 ? defaultValueIdx : paramValue.length() - "}".length());
			final Optional<String> defaultValueOpt = defaultValueIdx > 0
					? Optional.of(paramValue.substring(defaultValueIdx + 1, paramValue.length() - "}".length()))
					: Optional.empty();

			Optional<ParamManager> usedParamManagerOpt = paramManagerOpt;
			if (!paramManagerOpt.isPresent() && Node.getNode().getComponentSpace().contains("paramManager")) {
				usedParamManagerOpt = Optional.of(Node.getNode().getComponentSpace().resolve(ParamManager.class));
			}

			return (usedParamManagerOpt.isPresent()
					? usedParamManagerOpt.get().getOptionalParam(property)
					: getOptionalSysEnvParam(paramName, property))
							.or(() -> defaultValueOpt.map(defaultValue -> Param.of(paramName, defaultValue)));
		}
		return Optional.of(Param.of(paramName, paramValue));
	}

	private static Optional<Param> getOptionalSysEnvParam(final String paramName, final String property) {
		Assertion.check()
				.isNotBlank(paramName)
				.isNotBlank(property);
		// -----
		String paramValue = System.getProperty(property);
		if (paramValue == null) {
			paramValue = System.getenv().get(property);
		}
		return paramValue != null
				? Optional.of(Param.of(paramName, paramValue))
				: Optional.empty();
	}
}
