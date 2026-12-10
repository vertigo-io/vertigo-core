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
package io.vertigo.core.locale;

import java.io.Serializable;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.node.Node;
import io.vertigo.core.util.StringUtil;

/**
 * A message text: a message key or a default message, with the arguments of the message.
 * - the text reads its message in the current locale each time the client displays it
 * - the message of the dictionary has priority over the default message
 *
 * @author npiedeloup, pchretien
 */
public final class LocaleMessageText implements Serializable {
	private static final long serialVersionUID = 4723023230514051954L;
	// null when the text has only a default message
	private final LocaleMessageKey key;
	// null when the text has only a message key
	private final String defaultMsg;
	private final Serializable[] params;

	private LocaleMessageText(final String defaultMsg, final LocaleMessageKey key, final Serializable... params) {
		Assertion.check()
				.isNotNull(params)
				.isTrue(defaultMsg != null || key != null, "key or msg must be defined");
		//---
		this.key = key;
		this.defaultMsg = defaultMsg;
		this.params = params;
	}

	/**
	 * The text takes its message from the dictionary of the current locale.
	 *
	 * @param params the arguments of the placeholders {0}, {1}... of the message
	 */
	public static LocaleMessageText of(final LocaleMessageKey key, final Serializable... params) {
		Assertion.check().isNotNull(key, "the message key is required");
		//---
		return new LocaleMessageText(null, key, params);
	}

	/**
	 * The text has no message key: no dictionary changes the message.
	 *
	 * @param msg the message without format
	 * @param params the arguments of the placeholders {0}, {1}... of the message
	 */
	public static LocaleMessageText of(final String msg, final Serializable... params) {
		Assertion.check().isNotBlank(msg, "the message is required");
		//---
		return new LocaleMessageText(msg, null, params);
	}

	/**
	 * The text uses the default message when the dictionary has no message for the key.
	 *
	 * @param defaultMsg the message without format
	 * @param params the arguments of the placeholders {0}, {1}... of the message
	 */
	public static LocaleMessageText ofDefaultMsg(final String defaultMsg, final LocaleMessageKey key, final Serializable... params) {
		Assertion.check()
				.isNotBlank(defaultMsg, "the default message is required")
				.isNotNull(key, "the message key is required");
		//---
		return new LocaleMessageText(defaultMsg, key, params);
	}

	private Object[] getParams() {
		return params;
	}

	/**
	 * An error of the LocaleManager does not throw: the default message is used instead.
	 *
	 * @return the message with its arguments, or empty when there is no message and no default message
	 */
	public Optional<String> getDisplayOpt() {
		String msg = null;
		if (key != null) {
			// search the dictionary only when there is a key
			try {
				// the LocaleManager must be registered
				// without a current user, the LocaleManager gives the default locale
				final var localeManager = getLocaleManager();
				final Locale locale = localeManager.getCurrentLocale();
				msg = localeManager.getMessage(key, locale);
			} catch (final Exception e) {
				// no LocaleManager, or an error of the LocaleManager:
				// msg stays null, and the default message is used if there is one
			}
		}

		// no message for the key: use the default message
		if (msg == null) {
			msg = defaultMsg;
		}
		if (msg != null) {
			// always call StringUtil.format, with or without arguments
			return Optional.of(StringUtil.format(msg, getParams()));
		}

		return Optional.empty();
	}

	/**
	 * An error of the LocaleManager does not throw.
	 * When there is no message, the text is a panic message that shows the language and the message key.
	 */
	public String getDisplay() {
		return getDisplayOpt().orElseGet(() -> getPanicMessage());
	}

	private String getPanicMessage() {
		Locale locale = null;
		try {
			locale = getLocaleManager().getCurrentLocale();
		} catch (final Exception e) {
			// no LocaleManager: the panic message shows xx as the language
		}
		return new StringBuilder()
				.append("<<")
				.append(locale != null ? locale.getLanguage() : "xx")
				.append(":")
				.append(defaultMsg != null ? defaultMsg : key.name() + (params.length == 0 ? "" : Arrays.toString(params)))
				.append(">>")
				.toString();
	}

	@Override
	public String toString() {
		return getPanicMessage();
	}

	private static LocaleManager getLocaleManager() {
		return Node.getNode().getComponentSpace().resolve(LocaleManager.class);
	}
}
