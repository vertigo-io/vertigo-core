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
package io.vertigo.core.lang.json;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

import com.google.gson.JsonParseException;

import io.vertigo.core.lang.Assertion;

/**
 * Formats and parses the dates of JSON, in UTC.
 * - the output format is ISO8601 with milliseconds: yyyy-MM-dd'T'HH:mm:ss.SSS'Z'
 * - the parse also accepts ISO8601 without milliseconds, RFC 1123 and RFC 1036
 *
 * @author pchretien
 */
public final class UTCDateUtil {

	// the first format is also the output format
	private static final String[] INPUT_DATE_FORMATS = new String[] {
			"yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", //ISO8601
			"yyyy-MM-dd'T'HH:mm:ss'Z'", //ISO8601
			"EEE, dd MMM yyyy HH:mm:ss zzz", // RFC 822, updated by RFC 1123
			"EEEE, dd-MMM-yy HH:mm:ss zzz", // RFC 850, obsoleted by RFC 1036
			//not supported : "EEE MMM d HH:mm:ss yyyy", // ANSI C's asctime() format
	};

	private UTCDateUtil() {
		//private for util classes
	}

	/**
	 * Formats the date in UTC.
	 * But a date at midnight in the time zone of the JVM stays in this time zone.
	 * The result then ends with T00:00:00.000Z, so the day does not change.
	 */
	public static String formatISO8601(final Date date) {
		Assertion.check().isNotNull(date);
		//---
		//Use INPUT_DATE_FORMATS[0] => ISO8601 format
		return createDateFormat(INPUT_DATE_FORMATS[0], isTruncatedDate(date)).format(date);
	}

	public static String formatInstantISO8601(final Instant instant) {
		Assertion.check().isNotNull(instant);
		//---
		//Use INPUT_DATE_FORMATS[0] => ISO8601 format
		return DateTimeFormatter.ofPattern(INPUT_DATE_FORMATS[0]).withZone(ZoneId.of("UTC")).format(instant);
	}

	/**
	 * A string that ends with T00:00:00.000Z gives midnight in the time zone of the JVM, not in UTC.
	 * Throws a JsonParseException when no format matches.
	 */
	public static Date parse(final String inputDate) {
		Assertion.check().isNotBlank(inputDate);
		//---
		final boolean isTruncatedDate = isTruncatedDate(inputDate);
		for (final String format : INPUT_DATE_FORMATS) {
			try {
				return createDateFormat(format, isTruncatedDate).parse(inputDate);
			} catch (final ParseException e) {
				//try the next format
			}
		}
		throw new JsonParseException("Unsupported Date format " + inputDate);
	}

	/**
	 * Accepts the formats of {@link #parse}, always in UTC.
	 * The RFC formats read the names of days and months in the locale of the JVM.
	 * Throws a JsonParseException when no format matches.
	 */
	public static Instant parseInstant(final String inputDate) {
		Assertion.check().isNotBlank(inputDate);
		//---
		for (final String format : INPUT_DATE_FORMATS) {
			try {
				return Instant.from(DateTimeFormatter.ofPattern(format).withZone(ZoneId.of("UTC")).parse(inputDate));
			} catch (final DateTimeParseException e) {
				//try the next format
			}
		}
		throw new JsonParseException("Unsupported Instant format " + inputDate);
	}

	private static DateFormat createDateFormat(final String dateFormat, final boolean isTruncatedDate) {
		final DateFormat simpleDateFormat = new SimpleDateFormat(dateFormat, Locale.US);
		if (!isTruncatedDate) {
			simpleDateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
		}
		return simpleDateFormat;
	}

	// a truncated date has no time: it is at midnight in the time zone of the JVM
	private static boolean isTruncatedDate(final Date date) {
		final Calendar calendar = Calendar.getInstance();
		calendar.setTime(date);
		return calendar.get(Calendar.HOUR_OF_DAY) == 0 && calendar.get(Calendar.MINUTE) == 0 && calendar.get(Calendar.SECOND) == 0 && calendar.get(Calendar.MILLISECOND) == 0;
	}

	private static boolean isTruncatedDate(final String dateStr) {
		return dateStr.endsWith("T00:00:00.000Z");
	}
}
