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
package io.vertigo.core.lang;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

/**
 * The basic types of Vertigo, each with its Java class.
 *
 * @author pchretien
 */
public enum BasicType {
	Integer(Integer.class),
	Double(Double.class),
	Boolean(Boolean.class),
	String(String.class),
	LocalDate(LocalDate.class),
	Instant(Instant.class),
	BigDecimal(java.math.BigDecimal.class),
	Long(Long.class),
	DataStream(DataStream.class);

	private final Class<?> javaClass;

	BasicType(final Class<?> javaClass) {
		Assertion.check().isNotNull(javaClass);
		//-----
		this.javaClass = javaClass;
	}

	/**
	 * Returns true for LocalDate and Instant.
	 */
	public boolean isAboutDate() {
		return this == BasicType.LocalDate
				|| this == BasicType.Instant;
	}

	/**
	 * Returns true for Integer, Long, Double and BigDecimal.
	 */
	public boolean isNumber() {
		return this == BasicType.Double
				|| this == BasicType.BigDecimal
				|| this == BasicType.Long
				|| this == BasicType.Integer;
	}

	private static final Map<Class<?>, BasicType> CLASS_TO_TYPE = Map.ofEntries(
			Map.entry(Integer.class, BasicType.Integer),
			Map.entry(int.class, BasicType.Integer),
			Map.entry(Double.class, BasicType.Double),
			Map.entry(double.class, BasicType.Double),
			Map.entry(Boolean.class, BasicType.Boolean),
			Map.entry(boolean.class, BasicType.Boolean),
			Map.entry(String.class, BasicType.String),
			Map.entry(LocalDate.class, BasicType.LocalDate),
			Map.entry(Instant.class, BasicType.Instant),
			Map.entry(java.math.BigDecimal.class, BasicType.BigDecimal),
			Map.entry(Long.class, BasicType.Long),
			Map.entry(long.class, BasicType.Long),
			Map.entry(DataStream.class, BasicType.DataStream));

	public Class<?> getJavaClass() {
		return javaClass;
	}

	/**
	 * The primitive classes int, long, double and boolean give the type of their wrapper.
	 *
	 * @return empty when the class has no basic type
	 */
	public static Optional<BasicType> of(final Class<?> type) {
		Assertion.check().isNotNull(type);
		//---
		return Optional.ofNullable(CLASS_TO_TYPE.get(type));
	}
}
