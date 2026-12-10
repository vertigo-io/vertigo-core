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

import java.io.Serializable;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;

/**
 * A {@link ParameterizedType} that is {@link Serializable}, for Gson.
 * - the ParameterizedType of Gson 2.14.0 and later is not Serializable
 * - this type survives a Java serialization, for example in BerkeleyDB
 *
 * Example:
 *   // instead of TypeToken.getParameterized(ArrayList.class, MyItem.class).getType()
 *   Type type = SerializableParameterizedType.of(ArrayList.class, MyItem.class);
 *   gson.fromJson(json, type);
 *
 * @author npiedeloup
 */
public final class SerializableParameterizedType implements ParameterizedType, Serializable {

	private static final long serialVersionUID = 1L;

	private final Class<?> rawType;
	private final Type[] actualTypeArguments;
	private final Type ownerType;

	private SerializableParameterizedType(final Class<?> rawType, final Type... actualTypeArguments) {
		if (rawType == null) {
			throw new IllegalArgumentException("rawType must not be null");
		}
		this.rawType = rawType;
		this.actualTypeArguments = actualTypeArguments;
		this.ownerType = null; // a top-level type has no owner type
	}

	/**
	 * @param typeArguments each one must be Serializable too, for example a class or a SerializableParameterizedType
	 */
	public static SerializableParameterizedType of(final Class<?> rawType, final Type... typeArguments) {
		return new SerializableParameterizedType(rawType, typeArguments);
	}

	/**
	 * Copies a ParameterizedType, for example the one of TypeToken.getParameterized(...).getType().
	 * The copy keeps the type arguments as they are, so a nested type of Gson is still not Serializable.
	 */
	public static SerializableParameterizedType from(final ParameterizedType source) {
		return new SerializableParameterizedType(
				(Class<?>) source.getRawType(),
				source.getActualTypeArguments());
	}

	@Override
	public Type[] getActualTypeArguments() {
		return Arrays.copyOf(actualTypeArguments, actualTypeArguments.length);
	}

	@Override
	public Type getRawType() {
		return rawType;
	}

	@Override
	public Type getOwnerType() {
		return ownerType;
	}

	@Override
	public String toString() {
		return rawType.getName() + "<" + String.join(", ", Arrays.stream(actualTypeArguments)
				.map(Type::getTypeName)
				.toArray(String[]::new)) + ">";
	}

	// equal only to another SerializableParameterizedType, never to a ParameterizedType of Gson or of the JDK
	@Override
	public boolean equals(final Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		final SerializableParameterizedType that = (SerializableParameterizedType) o;
		return rawType.equals(that.rawType)
				&& Arrays.equals(actualTypeArguments, that.actualTypeArguments);
	}

	@Override
	public int hashCode() {
		int result = rawType.hashCode();
		result = 31 * result + Arrays.hashCode(actualTypeArguments);
		return result;
	}
}
