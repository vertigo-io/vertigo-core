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

import java.util.Objects;
import java.util.function.Supplier;

import io.vertigo.core.util.StringUtil;

/**
 * Checks the conditions of a contract (Design by Contract) in a chain of calls.
 * - each check throws an exception when its condition is false
 * - a message is a {@link StringUtil#format} pattern: {0} is the first argument
 * - the message is formatted only when the check fails
 *
 * Example:
 * Assertion.check()
 *         .isNotNull(object, "Object {0} required", objectName)
 *         .isTrue(value > 0, "Positive value required");
 *
 * @author pchretien, fconstantin
 */
public final class Assertion {
	private static final Assertion INSTANCE = new Assertion();

	private Assertion() {
		super();
	}

	/**
	 * Starts a chain of checks. All the chains share one instance, which has no state.
	 */
	public static Assertion check() {
		return INSTANCE;
	}

	/**
	 * Runs the checks of the supplier only when the condition is true.
	 */
	public Assertion when(final boolean condition, final Supplier<Assertion> assertionSupplier) {
		if (condition) {
			isValid(assertionSupplier);
		}
		return INSTANCE;
	}

	/**
	 * Throws a NullPointerException, with no message, when o is null.
	 */
	public Assertion isNotNull(final Object o) {
		Objects.requireNonNull(o);
		return this;
	}

	/**
	 * Throws a NullPointerException with the formatted message when o is null.
	 */
	public Assertion isNotNull(final Object o, final String msg, final Object... params) {
		//Warning: a boolean test autoboxes to a Boolean, which is never null. Use isTrue for a test.
		Objects.requireNonNull(o, () -> StringUtil.format(msg, params));
		return this;
	}

	/**
	 * Throws an IllegalArgumentException when o is not null.
	 */
	public Assertion isNull(final Object o) {
		return isNull(o, "this object must be null");
	}

	/**
	 * Throws an IllegalArgumentException with the formatted message when o is not null.
	 */
	public Assertion isNull(final Object o, final String msg, final Object... params) {
		if (o != null) {
			throw new IllegalArgumentException(StringUtil.format(msg, params));
		}
		return this;
	}

	/**
	 * Throws an IllegalStateException with the formatted message when test is false.
	 */
	public Assertion isTrue(final boolean test, final String msg, final Object... params) {
		if (!test) {
			throw new IllegalStateException(StringUtil.format(msg, params));
		}
		return this;
	}

	/**
	 * Throws an IllegalStateException with the formatted message when test is true.
	 */
	public Assertion isFalse(final boolean test, final String msg, final Object... params) {
		return isTrue(!test, msg, params);
	}

	/**
	 * Throws a NullPointerException when str is null.
	 * Throws an IllegalArgumentException when str is empty or has only white space.
	 */
	public Assertion isNotBlank(final String str) {
		return isNotBlank(str, "String must not be empty");
	}

	/**
	 * Throws a NullPointerException with the formatted message when str is null.
	 * Throws an IllegalArgumentException with the formatted message when str is empty or has only white space.
	 */
	public Assertion isNotBlank(final String str, final String msg, final Object... params) {
		isNotNull(str, msg, params);
		//---
		if (StringUtil.isBlank(str)) {
			throw new IllegalArgumentException(StringUtil.format(msg, params));
		}
		return this;
	}

	/**
	 * Runs the checks of the supplier in this chain. A failed check throws its own exception.
	 */
	public Assertion isValid(final Supplier<Assertion> assertionSupplier) {
		assertionSupplier.get();
		return this;
	}
}
