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

import java.io.Serializable;

import io.vertigo.core.locale.LocaleMessageKey;
import io.vertigo.core.locale.LocaleMessageText;

/**
 * An unchecked exception for an error that the end user sees, with a localized message.
 * - getMessage() gives the text in the locale that is current when the exception is created
 * - getMessageText() gives the message itself, with its key and its arguments
 *
 * @author fconstantin, pchretien
 */
public class VUserException extends RuntimeException {
	private static final long serialVersionUID = 33066445931128456L;
	private final LocaleMessageText messageText;

	public VUserException(final LocaleMessageText messageText) {
		// getDisplay does not throw an exception, so the constructor cannot fail here
		super(messageText.getDisplay());
		// keep the message text: getMessage() holds only its text in one locale
		this.messageText = messageText;
	}

	/**
	 * The message has no key: it is the same in all locales.
	 */
	public VUserException(final String defaultMsg, final Serializable... params) {
		this(LocaleMessageText.of(defaultMsg, params));
	}

	/**
	 * The LocaleManager finds the message by its key, in the current locale.
	 */
	public VUserException(final LocaleMessageKey key, final Serializable... params) {
		this(LocaleMessageText.of(key, params));
	}

	public final LocaleMessageText getMessageText() {
		return messageText;
	}
}
