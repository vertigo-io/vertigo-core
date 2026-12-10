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

import java.lang.reflect.InvocationTargetException;

import io.vertigo.core.util.StringUtil;

/**
 * An unchecked exception that wraps a checked exception, its cause.
 *
 * @author npiedeloup
 */
public final class WrappedException extends RuntimeException {
	private static final long serialVersionUID = 2209962160725174080L;

	private WrappedException(final String message, final Throwable cause) {
		super(message, cause);
	}

	/**
	 * Always throws, and never returns: the caller writes throw WrappedException.wrap(e).
	 * - an InvocationTargetException is replaced by its target exception
	 * - a RuntimeException or an Error is thrown as it is
	 * - a checked exception is wrapped in a new WrappedException, with the same message
	 */
	public static RuntimeException wrap(final Throwable th) {
		return wrap(th, null);
	}

	/**
	 * Same as {@link #wrap(Throwable)}, with a message that gives the context.
	 * - a checked exception is wrapped in a new WrappedException, with this message
	 * - a RuntimeException or an Error gets this message in a suppressed {@link VSystemException}
	 *
	 * @param msg a {@link StringUtil#format} pattern, or null or blank to keep the message of th
	 */
	public static RuntimeException wrap(final Throwable th, final String msg, final Object... params) {
		final Throwable t = th instanceof final InvocationTargetException ite
				? ite.getTargetException()
				: th;

		//The message of an unknown exception can be null.
		//Without a custom message, the new exception keeps the message of the cause, even when it is null.
		var hasCustomMessage = !StringUtil.isBlank(msg);
		final String message = hasCustomMessage ? StringUtil.format(msg, params) : t.getMessage();

		if (t instanceof final RuntimeException rte) {
			if (hasCustomMessage) {
				rte.addSuppressed(new VSystemException(message));
			}
			throw rte;
		}
		if (t instanceof final Error error) {
			if (hasCustomMessage) {
				error.addSuppressed(new VSystemException(message));
			}
			throw error;
		}
		throw new WrappedException(message, t);
	}

	public Throwable unwrap() {
		return getCause();
	}
}
