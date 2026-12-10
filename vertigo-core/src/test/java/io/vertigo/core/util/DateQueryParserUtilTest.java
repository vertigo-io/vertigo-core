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

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public final class DateQueryParserUtilTest {
	private static final String DATE_PATTERN = "dd/MM/yy";
	private static final Long DIFF_MS = 5 * 1000L;

	private static void assertEqualsLocalDate(final LocalDate expectedDate, final String query) {
		final LocalDate compareDate = DateUtil.parseToLocalDate(query, DATE_PATTERN);
		assertTrue(expectedDate.isEqual(compareDate));
	}

	private static void assertEqualsInstant(final Instant expectedDate, final String query) {
		final Instant compareInstant = DateUtil.parseToInstant(query, DATE_PATTERN);
		final long deltaInMillis = Math.abs(expectedDate.toEpochMilli() - compareInstant.toEpochMilli());
		assertTrue(deltaInMillis < DIFF_MS, "expects " + expectedDate + " and finds " + compareInstant);
	}

	@Test
	public void testWithError0() {
		Assertions.assertThrows(Exception.class,
				//no number and no unit after the sign
				() -> DateUtil.parseToLocalDate("now+", DATE_PATTERN));
	}

	@Test
	public void testWithError1() {
		Assertions.assertThrows(Exception.class,
				//an explicit number is necessary
				() -> DateUtil.parseToLocalDate("now+DAY", DATE_PATTERN));
	}

	@Test
	public void testWithError2() {
		Assertions.assertThrows(Exception.class,
				//a unit has one letter: Day is not a calendar unit
				() -> DateUtil.parseToLocalDate("now+1Day", DATE_PATTERN));
	}

	@Test
	public void testWithError3() {
		Assertions.assertThrows(Exception.class,
				//day is not a calendar unit
				() -> DateUtil.parseToLocalDate("now+1day", DATE_PATTERN));
	}

	@Test
	public void testWithError4() {
		Assertions.assertThrows(Exception.class,
				//D is not a calendar unit even if d is valid
				() -> DateUtil.parseToLocalDate("now+1D", DATE_PATTERN));
	}

	@Test
	public void testNow() {
		final LocalDate expectedDate = LocalDate.now();
		assertEqualsLocalDate(expectedDate, "now");
	}

	@Test
	public void testInstant() {
		final Instant expectedInstant = Instant.now();
		assertEqualsInstant(expectedInstant, "now");
	}

	@Test
	public void testAddDay() {
		final LocalDate expectedDate = LocalDate.now().plusDays(1);
		assertEqualsLocalDate(expectedDate, "now+1d");
	}

	@Test
	public void testAddWeek() {
		final LocalDate expectedDate = LocalDate.now().plusWeeks(5);
		assertEqualsLocalDate(expectedDate, "now+5w");
	}

	@Test
	public void testAddDays() {
		final LocalDate expectedDate = LocalDate.now().plusDays(2);
		assertEqualsLocalDate(expectedDate, "now+2d");
	}

	@Test
	public void testRemoveDays() {
		final LocalDate expectedDate = LocalDate.now().minusDays(12);
		assertEqualsLocalDate(expectedDate, "now-12d");
	}

	/**
	 * The unit of a month is M, in upper case: m is the unit of a minute.
	 */
	@Test
	public void testAddMonths() {
		final LocalDate expectedDate = LocalDate.now().plusMonths(3);
		assertEqualsLocalDate(expectedDate, "now+3M");
	}

	@Test
	public void testAddYears() {
		final LocalDate expectedDate = LocalDate.now().plusYears(5);
		assertEqualsLocalDate(expectedDate, "now+5y");
	}

	@Test
	public void testAddHours() {
		final Instant expectedInstant = Instant.now().plus(50, ChronoUnit.HOURS);
		assertEqualsInstant(expectedInstant, "now+50h");
	}

	@Test
	public void testFixedDate() {
		final LocalDate expectedDate = LocalDate.of(2014, 5, 25);
		assertEqualsLocalDate(expectedDate, "25/05/14");
	}
}
