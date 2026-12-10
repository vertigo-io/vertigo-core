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
package io.vertigo.core.util;

import java.time.Instant;
import java.time.LocalDate;

import io.vertigo.core.lang.Assertion;

/**
 * Parses a date expression, relative to now or absolute, into a LocalDate or an Instant.
 *
 * @author npiedeloup, pchretien
 */
public final class DateUtil {
	private DateUtil() {
		super();
	}

	/**
	 * Accepts now, now+Nu or now-Nu (N units u), or a date that follows datePattern.
	 * - the units are y (year), M (month), w (week) and d (day)
	 * - examples: now-6d, now+2w, now-12M, or 06/12/2003 with dd/MM/yyyy
	 *
	 * @param datePattern a {@link java.time.format.DateTimeFormatter} pattern with no H and no m, for example dd/MM/yyyy
	 */
	public static LocalDate parseToLocalDate(final String dateExpression, final String datePattern) {
		Assertion.check()
				.isNotBlank(dateExpression)
				.isNotBlank(datePattern);
		//---
		return DateQueryParserUtil.parseAsLocalDate(dateExpression, datePattern);
	}

	/**
	 * Accepts only now, now+Nu or now-Nu (N units u): an absolute date is refused.
	 * - the units are y (year), M (month), w (week), d (day), h (hour), m (minute) and s (second)
	 * - M is a month and m is a minute: the case counts
	 *
	 * @param datePattern checked, but not used
	 */
	public static Instant parseToInstant(final String dateExpression, final String datePattern) {
		Assertion.check()
				.isNotBlank(dateExpression)
				.isNotBlank(datePattern);
		//---
		return DateQueryParserUtil.parseAsInstant(dateExpression, datePattern);
	}
}
