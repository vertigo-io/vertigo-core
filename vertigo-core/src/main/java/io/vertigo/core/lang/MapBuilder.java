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

import java.util.HashMap;
import java.util.Map;

/**
 * Builds a Map step by step.
 * - a null key throws a NullPointerException
 * - a null value throws a NullPointerException, except with putNullable
 * - build() can make the map unmodifiable
 *
 * @author pchretien
 */
public final class MapBuilder<K, V> implements Builder<Map<K, V>> {
	private final Map<K, V> myMap = new HashMap<>();
	private boolean unmodifiable;

	/**
	 * Throws an IllegalArgumentException when the key is already in the map.
	 * The map then keeps the new value.
	 */
	public MapBuilder<K, V> putCheckKeyNotExists(final K key, final V value) {
		Assertion.check()
				.isNotNull(key)
				.isNotNull(value);
		//-----
		final Object previous = myMap.put(key, value);
		Assertion.check()
				.isNull(previous, "Data with key '{0}' already registered", key);
		return this;
	}

	public MapBuilder<K, V> putAll(final Map<K, V> map) {
		Assertion.check()
				.isNotNull(map, "map cannot be null");
		//-----
		map.forEach(this::put);
		return this;
	}

	public MapBuilder<K, V> put(final K key, final V value) {
		Assertion.check()
				.isNotNull(key, "key cannot be null")
				.isNotNull(value, "value cannot be null");
		//-----
		myMap.put(key, value);
		return this;
	}

	/**
	 * Does nothing when value is null.
	 */
	public MapBuilder<K, V> putNullable(final K key, final V value) {
		Assertion.check()
				.isNotNull(key, "key cannot be null");
		//-----
		if (value != null) {
			myMap.put(key, value);
		}
		return this;
	}

	/**
	 * build() then returns an unmodifiable copy.
	 * Without this call, build() returns the map of the builder itself.
	 */
	public MapBuilder<K, V> unmodifiable() {
		unmodifiable = true;
		return this;
	}

	@Override
	public Map<K, V> build() {
		return unmodifiable ? Map.copyOf(myMap) : myMap;
	}
}
