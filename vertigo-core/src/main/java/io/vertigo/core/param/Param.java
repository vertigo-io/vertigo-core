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

import java.util.regex.Pattern;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.VSystemException;

/**
 * A param: a name and a value, kept as a String.
 * - the name is a list of words, separated by a dot, an underscore or a hyphen
 * - each word of the name starts with a letter, then has only letters and digits
 *
 * @author pchretien
 */
public record Param(
		String name,
		String value) {
	private static final String TRUE = "true";
	private static final String FALSE = "false";

	private static final Pattern REGEX_PARAM_NAME = Pattern
			.compile("([a-zA-Z][a-zA-Z0-9]*+)([\\._-][a-zA-Z][a-zA-Z0-9]*+){0,200}");

	public Param {
		Assertion.check()
				.isNotBlank(name)
				.isTrue(REGEX_PARAM_NAME.matcher(name).matches(), "param '{0}' must match pattern {1}", name, REGEX_PARAM_NAME)
				.isNotNull(value);
	}

	public static Param of(final String name, final Integer value) {
		return new Param(name, Integer.toString(value));
	}

	public static Param of(final String name, final String value) {
		return new Param(name, value);
	}

	/**
	 * A boolean value is true or false, in upper case or lower case.
	 *
	 * @param paramType String, Boolean, Integer or Long, or their primitive types
	 * @throws VSystemException when the type is not supported, or when the value does not convert to it
	 */
	public <O> O getValue(final Class<O> paramType) {
		Assertion.check().isNotNull(paramType);
		// -----
		return (O) parse(name, paramType, value);
	}

	public String getValueAsString() {
		return getValue(String.class);
	}

	public int getValueAsInt() {
		return getValue(int.class);
	}

	public long getValueAsLong() {
		return getValue(long.class);
	}

	public boolean getValueAsBoolean() {
		return getValue(boolean.class);
	}

	private static Object parse(final String paramName, final Class<?> paramType, final String paramValue) {
		Assertion.check()
				.isNotNull(paramName)
				.isNotNull(paramType)
				.isNotNull(paramValue);
		// -----
		try {
			if (String.class.equals(paramType)) {
				return paramValue;
			} else if (Boolean.class.equals(paramType) || boolean.class.equals(paramType)) {
				return toBoolean(paramName, paramValue);
			} else if (Integer.class.equals(paramType) || int.class.equals(paramType)) {
				return Integer.valueOf(paramValue);
			} else if (Long.class.equals(paramType) || long.class.equals(paramType)) {
				return Long.valueOf(paramValue);
			} else {
				throw new IllegalArgumentException("type '" + paramType + "' unsupported");
			}
		} catch (final Exception e) {
			throw new VSystemException(e, "Param :{0} with value :{1} can't be cast into '{2}'",
					paramName, paramValue, paramType);
		}
	}

	private static boolean toBoolean(final String paramName, final String paramValue) {
		if (!(TRUE.equalsIgnoreCase(paramValue) || FALSE.equalsIgnoreCase(paramValue))) {
			throw new VSystemException("Param :{0} with value :{1} can't be cast into 'boolean'", paramName,
					paramValue);
		}
		return Boolean.parseBoolean(paramValue);
	}

}
