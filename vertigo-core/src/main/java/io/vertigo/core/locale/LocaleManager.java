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

import java.time.ZoneId;
import java.util.Locale;
import java.util.function.Supplier;

import io.vertigo.core.node.component.Manager;

/**
 * Keeps the messages of the node, with one dictionary for each locale.
 * - the client adds the messages with a resource bundle and the message keys of an enum
 * - {@link LocaleMessageText} gives a message text in the current locale
 *
 * @author pchretien
 */
public interface LocaleManager extends Manager {

	/**
	 * The supplier gives the locale of the current context, for example of the current user.
	 * The manager accepts only one supplier.
	 * When the supplier gives null or a locale that the node does not manage, the current locale is the default locale.
	 */
	void registerLocaleSupplier(Supplier<Locale> localeSupplier);

	/**
	 * The supplier gives the zone of the current context, for example of the current user.
	 * The manager accepts only one supplier.
	 * When the supplier gives null, the current zone is the default zone.
	 */
	void registerZoneSupplier(Supplier<ZoneId> zoneSupplier);

	/**
	 * Each locale must have its bundle, with exactly the keys of the enum.
	 * The manager refuses a key that is already in the dictionary.
	 * Call it during the boot: the method is not synchronized.
	 *
	 * @param baseName the base name of the resource bundle, as in io.vertigo.MyResources
	 * @param enums the message keys, as given by MyResources.values()
	 */
	void add(String baseName, LocaleMessageKey[] enums);

	/**
	 * Replaces the messages that the bundle gives, and keeps the other messages.
	 * A locale can have no bundle, and a bundle can give only some keys of the enum.
	 * Call it during the boot: the method is not synchronized.
	 *
	 * @param baseName the base name of the resource bundle, as in io.vertigo.MyResources
	 * @param enums the message keys, as given by MyResources.values()
	 */
	void override(String baseName, LocaleMessageKey[] enums);

	/**
	 * @param locale a locale that the node manages
	 * @return the message without format, or null when the dictionary has no message for the key
	 */
	String getMessage(LocaleMessageKey messageKey, Locale locale);

	/**
	 * Gives the locale of the registered supplier.
	 * When there is no supplier or no managed locale, the manager gives the default locale.
	 */
	Locale getCurrentLocale();

	/**
	 * Gives the zone of the registered supplier.
	 * When there is no supplier or no zone, the manager gives the default zone.
	 */
	ZoneId getCurrentZoneId();
}
